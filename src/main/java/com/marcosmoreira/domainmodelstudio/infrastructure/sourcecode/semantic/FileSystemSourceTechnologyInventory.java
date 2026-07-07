package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.DetectedSourceTechnology;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyInventory;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyInventoryPort;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/** Inventario de dependencias de descriptores conocidos; no ejecuta builds ni gestores de paquetes. */
public final class FileSystemSourceTechnologyInventory implements SourceTechnologyInventoryPort {
    private static final Pattern GRADLE_COORDINATE = Pattern.compile("['\"]([^'\"]+):([^'\"]+):([^'\"]+)['\"]");
    private static final Pattern REQUIREMENT = Pattern.compile("(?i)^\\s*([A-Za-z0-9_.-]+)\\s*(?:\\[[^]]*])?\\s*([<>=!~^]{1,3}\\s*[^;\\s#]+)?");
    private static final Pattern TOML_ASSIGNMENT = Pattern.compile("^\\s*([A-Za-z0-9_.-]+)\\s*=\\s*(['\"])(.*?)\\2\\s*(?:#.*)?$");
    private final SourceTechnologyStructuralRiskHeuristic riskHeuristic;

    public FileSystemSourceTechnologyInventory() {
        this(new SourceTechnologyStructuralRiskHeuristic());
    }

    FileSystemSourceTechnologyInventory(SourceTechnologyStructuralRiskHeuristic riskHeuristic) {
        this.riskHeuristic = riskHeuristic;
    }

    @Override
    public SourceTechnologyInventory detect(SourceCodeImportRequest request, SourceScanResult scan) {
        if (request == null || scan == null) {
            throw new IllegalArgumentException("El inventario requiere solicitud y escaneo.");
        }
        List<String> warnings = new ArrayList<>();
        Map<String, MutableDetection> detections = new LinkedHashMap<>();
        for (SourceRoot root : scan.sourceRoots()) {
            SourceLanguage language = primaryLanguage(root);
            inspectJson(root, root.path().resolve("package.json"), language, detections, warnings);
            inspectPom(root, root.path().resolve("pom.xml"), detections, warnings);
            inspectGradle(root, root.path().resolve("build.gradle"), detections, warnings);
            inspectGradle(root, root.path().resolve("build.gradle.kts"), detections, warnings);
            inspectRequirements(root, root.path().resolve("requirements.txt"), detections, warnings);
            inspectPyproject(root, root.path().resolve("pyproject.toml"), detections, warnings);
        }

        for (MutableDetection detection : detections.values()) {
            riskHeuristic.structuralSignal(
                    detection.technologyId,
                    detection.language,
                    scan.filesForRoot(detection.sourceRootId))
                    .ifPresent(evidence -> {
                        detection.potentialStructuralImpact = true;
                        detection.addEvidence(evidence);
                    });
        }
        return new SourceTechnologyInventory(
                request.projectRoot(),
                detections.values().stream().map(MutableDetection::freeze).toList(),
                warnings);
    }

    private static void inspectJson(
            SourceRoot root,
            Path path,
            SourceLanguage language,
            Map<String, MutableDetection> detections,
            List<String> warnings
    ) {
        if (!Files.isRegularFile(path)) return;
        try {
            Map<String, Object> json = MinimalJsonParser.object(MinimalJsonParser.parse(Files.readString(path)));
            for (String section : List.of("dependencies", "devDependencies", "peerDependencies", "optionalDependencies")) {
                for (Map.Entry<String, Object> entry : MinimalJsonParser.object(json.get(section)).entrySet()) {
                    add(detections, root, canonicalNpmId(entry.getKey()), entry.getKey(), language,
                            cleanVersion(MinimalJsonParser.string(entry.getValue())),
                            new SourceTechnologyEvidence(SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR,
                                    relative(root, path), section + "." + entry.getKey()));
                }
            }
        } catch (IOException | RuntimeException exception) {
            warnings.add("No se pudo inventariar " + path + ": " + detail(exception));
        }
    }

    private static void inspectPom(
            SourceRoot root,
            Path path,
            Map<String, MutableDetection> detections,
            List<String> warnings
    ) {
        if (!Files.isRegularFile(path)) return;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(Files.readString(path))));
            NodeList dependencies = document.getElementsByTagName("dependency");
            for (int i = 0; i < dependencies.getLength(); i++) {
                Element dependency = (Element) dependencies.item(i);
                String group = child(dependency, "groupId");
                String artifact = child(dependency, "artifactId");
                if (artifact.isBlank()) continue;
                String rawId = group.isBlank() ? artifact : group + ":" + artifact;
                add(detections, root, canonicalMavenId(group, artifact), artifact, SourceLanguage.JAVA,
                        cleanVersion(child(dependency, "version")),
                        new SourceTechnologyEvidence(SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR,
                                relative(root, path), rawId));
            }
        } catch (Exception exception) {
            warnings.add("No se pudo inventariar " + path + ": " + detail(exception));
        }
    }

    private static void inspectGradle(
            SourceRoot root,
            Path path,
            Map<String, MutableDetection> detections,
            List<String> warnings
    ) {
        if (!Files.isRegularFile(path)) return;
        try {
            Matcher matcher = GRADLE_COORDINATE.matcher(Files.readString(path));
            while (matcher.find()) {
                String group = matcher.group(1);
                String artifact = matcher.group(2);
                add(detections, root, canonicalMavenId(group, artifact), artifact, SourceLanguage.JAVA,
                        cleanVersion(matcher.group(3)),
                        new SourceTechnologyEvidence(SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR,
                                relative(root, path), group + ":" + artifact));
            }
        } catch (IOException exception) {
            warnings.add("No se pudo inventariar " + path + ": " + detail(exception));
        }
    }

    private static void inspectRequirements(
            SourceRoot root,
            Path path,
            Map<String, MutableDetection> detections,
            List<String> warnings
    ) {
        if (!Files.isRegularFile(path)) return;
        try {
            for (String raw : Files.readAllLines(path)) {
                String line = raw.strip();
                if (line.isBlank() || line.startsWith("#") || line.startsWith("-")) continue;
                Matcher matcher = REQUIREMENT.matcher(line);
                if (!matcher.find()) continue;
                String id = normalizePythonId(matcher.group(1));
                add(detections, root, id, matcher.group(1), SourceLanguage.PYTHON,
                        cleanVersion(matcher.group(2)),
                        new SourceTechnologyEvidence(SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR,
                                relative(root, path), line));
            }
        } catch (IOException exception) {
            warnings.add("No se pudo inventariar " + path + ": " + detail(exception));
        }
    }

    private static void inspectPyproject(
            SourceRoot root,
            Path path,
            Map<String, MutableDetection> detections,
            List<String> warnings
    ) {
        if (!Files.isRegularFile(path)) return;
        try {
            boolean dependencyBlock = false;
            String section = "";
            for (String raw : Files.readAllLines(path)) {
                String line = raw.strip();
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.substring(1, line.length() - 1).strip().toLowerCase(Locale.ROOT);
                    dependencyBlock = false;
                    continue;
                }
                if ("project".equals(section) && line.startsWith("dependencies") && line.contains("[")) {
                    dependencyBlock = true;
                }
                if (dependencyBlock) {
                    Matcher quoted = Pattern.compile("['\"]([A-Za-z0-9_.-]+)(?:\\[[^]]*])?([^'\"]*)['\"]").matcher(line);
                    while (quoted.find()) {
                        String id = normalizePythonId(quoted.group(1));
                        add(detections, root, id, quoted.group(1), SourceLanguage.PYTHON,
                                cleanVersion(quoted.group(2)),
                                new SourceTechnologyEvidence(SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR,
                                        relative(root, path), quoted.group()));
                    }
                    if (line.contains("]")) dependencyBlock = false;
                }
                if ("tool.poetry.dependencies".equals(section)) {
                    Matcher assignment = TOML_ASSIGNMENT.matcher(raw);
                    if (assignment.matches() && !"python".equalsIgnoreCase(assignment.group(1))) {
                        String id = normalizePythonId(assignment.group(1));
                        add(detections, root, id, assignment.group(1), SourceLanguage.PYTHON,
                                cleanVersion(assignment.group(3)),
                                new SourceTechnologyEvidence(SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR,
                                        relative(root, path), raw.strip()));
                    }
                }
            }
        } catch (IOException exception) {
            warnings.add("No se pudo inventariar " + path + ": " + detail(exception));
        }
    }

    private static void add(
            Map<String, MutableDetection> detections,
            SourceRoot root,
            String technologyId,
            String displayName,
            SourceLanguage language,
            String version,
            SourceTechnologyEvidence evidence
    ) {
        if (technologyId == null || technologyId.isBlank()) return;
        String key = root.id() + "::" + technologyId.toLowerCase(Locale.ROOT);
        detections.computeIfAbsent(key, ignored -> new MutableDetection(
                        technologyId, displayName, root.id(), language, version))
                .mergeVersion(version)
                .addEvidence(evidence);
    }

    private static String canonicalNpmId(String value) {
        return switch (value) {
            case "@angular/core" -> "angular-core";
            default -> value;
        };
    }

    private static String canonicalMavenId(String group, String artifact) {
        if (("org.springframework.boot".equals(group) || group.startsWith("org.springframework"))) return "spring-framework";
        if ("org.projectlombok".equals(group) && "lombok".equals(artifact)) return "lombok";
        if (group.startsWith("jakarta.persistence") || group.startsWith("javax.persistence")) return "jpa";
        return group.isBlank() ? artifact : group + ":" + artifact;
    }

    private static String normalizePythonId(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static SourceLanguage primaryLanguage(SourceRoot root) {
        return root.languageVersions().stream().map(value -> value.language())
                .filter(value -> value != SourceLanguage.UNKNOWN).findFirst().orElse(SourceLanguage.UNKNOWN);
    }

    private static String child(Element parent, String name) {
        NodeList values = parent.getElementsByTagName(name);
        return values.getLength() == 0 ? "" : values.item(0).getTextContent().strip();
    }

    private static String cleanVersion(String value) {
        if (value == null) return "";
        return value.strip().replaceFirst("^[<>=!~^\\s]+", "").replaceAll("[;,]$", "");
    }

    private static String relative(SourceRoot root, Path path) {
        try { return root.path().relativize(path).toString(); }
        catch (RuntimeException ignored) { return path.toString(); }
    }

    private static String detail(Exception exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? exception.getClass().getSimpleName() : exception.getMessage().strip();
    }

    private static final class MutableDetection {
        private final String technologyId;
        private final String displayName;
        private final String sourceRootId;
        private final SourceLanguage language;
        private String versionHint;
        private boolean potentialStructuralImpact;
        private final List<SourceTechnologyEvidence> evidence = new ArrayList<>();

        private MutableDetection(String technologyId, String displayName, String sourceRootId,
                                 SourceLanguage language, String versionHint) {
            this.technologyId = technologyId;
            this.displayName = displayName;
            this.sourceRootId = sourceRootId;
            this.language = language;
            this.versionHint = versionHint == null ? "" : versionHint;
        }

        private MutableDetection mergeVersion(String value) {
            if (versionHint.isBlank() && value != null && !value.isBlank()) versionHint = value;
            return this;
        }

        private MutableDetection addEvidence(SourceTechnologyEvidence value) {
            if (value != null && !evidence.contains(value)) evidence.add(value);
            return this;
        }

        private DetectedSourceTechnology freeze() {
            return new DetectedSourceTechnology(technologyId, displayName, sourceRootId, language,
                    versionHint, potentialStructuralImpact, evidence);
        }
    }
}
