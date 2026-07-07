package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Descubridor local de JDKs. Solo consume configuración declarativa (entorno, PATH,
 * Maven toolchains y Gradle properties); no ejecuta scripts del proyecto.
 */
public final class DefaultJavaToolchainLocator implements JavaToolchainLocator {
    private static final Pattern CONFIGURED_HOME_KEY = Pattern.compile("(?i)(?:JAVA|JDK)(?:_?\\d+)?_HOME");
    private final JavaToolchainDiscoverySettings settings;
    private final Map<String, String> environment;
    private final Path userHome;

    public DefaultJavaToolchainLocator() {
        this(JavaToolchainDiscoverySettings.defaults(), System.getenv(),
                Path.of(System.getProperty("user.home", ".")));
    }

    DefaultJavaToolchainLocator(JavaToolchainDiscoverySettings settings,
                                Map<String, String> environment,
                                Path userHome) {
        this.settings = settings == null ? JavaToolchainDiscoverySettings.defaults() : settings;
        this.environment = Map.copyOf(environment == null ? Map.of() : environment);
        this.userHome = userHome == null ? Path.of(".") : userHome.toAbsolutePath().normalize();
    }

    @Override
    public List<JavaToolchain> discover(SourceRoot sourceRoot) {
        LinkedHashMap<Path, Candidate> candidates = new LinkedHashMap<>();
        addCandidate(candidates, Path.of(System.getProperty("java.home", ".")),
                JavaToolchainOrigin.CURRENT_RUNTIME, "java.home del proceso DMS", Map.of("current", "true"));
        explicitHomes().forEach(path -> addCandidate(candidates, path,
                JavaToolchainOrigin.EXPLICIT_CONFIGURATION, "Configuración explícita DMS", Map.of()));
        environmentHomes().forEach(entry -> addCandidate(candidates, entry.path(),
                JavaToolchainOrigin.ENVIRONMENT, "Variable " + entry.label(), Map.of("env", entry.label())));
        mavenToolchains().forEach(entry -> addCandidate(candidates, entry.path(),
                JavaToolchainOrigin.MAVEN_TOOLCHAINS, entry.label(), entry.tokens()));
        gradleHomes(sourceRoot).forEach(entry -> addCandidate(candidates, entry.path(),
                JavaToolchainOrigin.GRADLE_CONFIGURATION, entry.label(), entry.tokens()));
        pathHomes().forEach(path -> addCandidate(candidates, path,
                JavaToolchainOrigin.PATH, "PATH", Map.of()));

        List<JavaToolchain> result = new ArrayList<>();
        for (Candidate candidate : candidates.values()) {
            if (result.size() >= settings.maxCandidates()) break;
            probe(candidate).ifPresent(result::add);
        }
        result.sort(Comparator
                .comparing(JavaToolchain::currentRuntime).reversed()
                .thenComparing(Comparator.comparingInt(JavaToolchain::featureVersion).reversed())
                .thenComparing(toolchain -> toolchain.home().toString()));
        return List.copyOf(result);
    }

    private List<Path> explicitHomes() {
        LinkedHashSet<Path> paths = new LinkedHashSet<>();
        addDelimitedHomes(paths, System.getProperty("dms.java.toolchain.homes", ""));
        addDelimitedHomes(paths, environment.getOrDefault("DMS_JAVA_TOOLCHAIN_HOMES", ""));
        return List.copyOf(paths);
    }

    private static void addDelimitedHomes(Set<Path> paths, String raw) {
        if (raw == null || raw.isBlank()) return;
        for (String value : raw.split(Pattern.quote(System.getProperty("path.separator", ":")))) {
            if (!value.isBlank()) paths.add(Path.of(value.strip()));
        }
    }

    private List<LabeledPath> environmentHomes() {
        List<LabeledPath> result = new ArrayList<>();
        environment.forEach((key, value) -> {
            if (CONFIGURED_HOME_KEY.matcher(key).matches() && value != null && !value.isBlank()) {
                result.add(new LabeledPath(key, Path.of(value.strip())));
            }
        });
        return result;
    }

    /** Lee jdkHome y conserva los tokens provides para matching exacto posterior. */
    private List<ConfiguredCandidate> mavenToolchains() {
        Path file = userHome.resolve(".m2").resolve("toolchains.xml");
        if (!Files.isRegularFile(file)) return List.of();
        try {
            DocumentBuilderFactory factory = secureXmlFactory();
            var document = factory.newDocumentBuilder().parse(file.toFile());
            NodeList toolchains = document.getElementsByTagName("toolchain");
            List<ConfiguredCandidate> result = new ArrayList<>();
            for (int i = 0; i < toolchains.getLength(); i++) {
                if (!(toolchains.item(i) instanceof Element toolchain)) continue;
                if (!"jdk".equalsIgnoreCase(childText(toolchain, "type"))) continue;
                Element configuration = firstChild(toolchain, "configuration");
                String home = childText(configuration, "jdkHome");
                if (home.isBlank()) continue;
                Map<String, String> tokens = new LinkedHashMap<>();
                Element provides = firstChild(toolchain, "provides");
                if (provides != null) {
                    NodeList children = provides.getChildNodes();
                    for (int j = 0; j < children.getLength(); j++) {
                        if (children.item(j) instanceof Element child) {
                            String value = child.getTextContent() == null ? "" : child.getTextContent().strip();
                            if (!value.isBlank()) tokens.put(child.getTagName().toLowerCase(Locale.ROOT), value);
                        }
                    }
                }
                result.add(new ConfiguredCandidate("~/.m2/toolchains.xml#jdk[" + i + "]",
                        Path.of(home), Map.copyOf(tokens)));
            }
            return List.copyOf(result);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    /**
     * Descubrimiento declarativo Gradle: JVM del build y ubicaciones de instalaciones.
     * Las fuentes son aditivas; no se ejecuta Gradle.
     */
    private List<ConfiguredCandidate> gradleHomes(SourceRoot sourceRoot) {
        LinkedHashSet<Path> files = new LinkedHashSet<>();
        files.add(userHome.resolve(".gradle").resolve("gradle.properties"));
        if (sourceRoot != null) {
            Path cursor = sourceRoot.path().toAbsolutePath().normalize();
            for (int i = 0; cursor != null && i < 8; i++, cursor = cursor.getParent()) {
                files.add(cursor.resolve("gradle.properties"));
            }
        }
        List<ConfiguredCandidate> result = new ArrayList<>();
        for (Path file : files) {
            if (!Files.isRegularFile(file)) continue;
            Properties properties = new Properties();
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
                String daemonHome = properties.getProperty("org.gradle.java.home", "").strip();
                if (!daemonHome.isBlank()) {
                    result.add(new ConfiguredCandidate(file + "#org.gradle.java.home",
                            resolveConfiguredPath(file, daemonHome), Map.of()));
                }
                String installations = properties.getProperty("org.gradle.java.installations.paths", "").strip();
                for (String raw : splitCommaSeparated(installations)) {
                    result.add(new ConfiguredCandidate(file + "#org.gradle.java.installations.paths",
                            resolveConfiguredPath(file, raw), Map.of()));
                }
                String fromEnv = properties.getProperty("org.gradle.java.installations.fromEnv", "").strip();
                for (String envName : splitCommaSeparated(fromEnv)) {
                    String home = environment.getOrDefault(envName, "").strip();
                    if (!home.isBlank()) {
                        result.add(new ConfiguredCandidate(file + "#org.gradle.java.installations.fromEnv=" + envName,
                                Path.of(home), Map.of("env", envName)));
                    }
                }
            } catch (IOException ignored) {
                // Un descriptor ilegible no invalida el resto del descubrimiento.
            }
        }
        return List.copyOf(result);
    }

    private static List<String> splitCommaSeparated(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        List<String> result = new ArrayList<>();
        for (String item : raw.split(",")) {
            if (!item.isBlank()) result.add(item.strip());
        }
        return List.copyOf(result);
    }

    private Path resolveConfiguredPath(Path propertiesFile, String raw) {
        String expanded = raw.strip();
        if (expanded.startsWith("~" + java.io.File.separator) || expanded.startsWith("~/")) {
            expanded = userHome + expanded.substring(1);
        }
        Path path = Path.of(expanded);
        if (path.isAbsolute()) return path;
        Path parent = propertiesFile.getParent();
        return parent == null ? path : parent.resolve(path).normalize();
    }

    private List<Path> pathHomes() {
        String rawPath = environment.getOrDefault("PATH", System.getenv("PATH"));
        if (rawPath == null || rawPath.isBlank()) return List.of();
        String executable = isWindows() ? "java.exe" : "java";
        LinkedHashSet<Path> result = new LinkedHashSet<>();
        for (String item : rawPath.split(Pattern.quote(System.getProperty("path.separator", ":")))) {
            if (item.isBlank()) continue;
            Path java = Path.of(item).resolve(executable);
            if (!Files.isRegularFile(java)) continue;
            try {
                Path real = java.toRealPath();
                Path bin = real.getParent();
                if (bin != null && bin.getParent() != null) result.add(bin.getParent());
            } catch (IOException ignored) {
                Path bin = java.toAbsolutePath().normalize().getParent();
                if (bin != null && bin.getParent() != null) result.add(bin.getParent());
            }
        }
        return List.copyOf(result);
    }

    private static void addCandidate(Map<Path, Candidate> candidates, Path rawHome,
                                     JavaToolchainOrigin origin, String evidence,
                                     Map<String, String> candidateTokens) {
        if (rawHome == null) return;
        Path home = normalizeHome(rawHome);
        Map<String, String> tokensToMerge = new LinkedHashMap<>(candidateTokens == null ? Map.of() : candidateTokens);
        LinkedHashSet<String> environments = new LinkedHashSet<>();
        if (origin != JavaToolchainOrigin.MAVEN_TOOLCHAINS) {
            String rawEnv = tokensToMerge.remove("env");
            addEnvironmentNames(environments, rawEnv);
        }
        Candidate existing = candidates.get(home);
        if (existing == null) {
            Map<String, String> tokens = new LinkedHashMap<>();
            mergeTokens(tokens, tokensToMerge);
            candidates.put(home, new Candidate(home, origin, new ArrayList<>(List.of(evidence)), tokens, environments));
        } else {
            if (!existing.evidence().contains(evidence)) existing.evidence().add(evidence);
            mergeTokens(existing.providedTokens(), tokensToMerge);
            existing.environmentNames().addAll(environments);
        }
    }

    private static void addEnvironmentNames(Set<String> target, String raw) {
        if (raw == null || raw.isBlank()) return;
        for (String item : raw.split(",")) {
            if (!item.isBlank()) target.add(item.strip());
        }
    }

    private static void mergeTokens(Map<String, String> target, Map<String, String> source) {
        if (source == null) return;
        source.forEach((key, value) -> {
            if (key != null && value != null && !key.isBlank() && !value.isBlank()) {
                String normalizedKey = key.strip().toLowerCase(Locale.ROOT);
                String previous = target.get(normalizedKey);
                if (previous == null || previous.equalsIgnoreCase(value.strip())) {
                    target.put(normalizedKey, value.strip());
                } else {
                    // Dos toolchain definitions para el mismo home no deben borrar evidencia previa.
                    target.put(normalizedKey, previous);
                }
            }
        });
    }

    private Optional<JavaToolchain> probe(Candidate candidate) {
        Path home = candidate.home();
        Path java = home.resolve("bin").resolve(isWindows() ? "java.exe" : "java");
        Path javac = home.resolve("bin").resolve(isWindows() ? "javac.exe" : "javac");
        if (!Files.isRegularFile(java) || !Files.isRegularFile(javac)) return Optional.empty();
        JavaRuntimeMetadataProbe.Metadata metadata = JavaRuntimeMetadataProbe.readReleaseFile(home)
                .orElseGet(() -> JavaRuntimeMetadataProbe.probeJavaVersion(java, settings.probeTimeout()).orElse(null));
        if (metadata == null || metadata.feature() <= 0) return Optional.empty();
        boolean current = sameHome(home, Path.of(System.getProperty("java.home", ".")));
        String id = "java-toolchain-" + Integer.toHexString(home.toString().hashCode()) + "-jdk" + metadata.feature();
        List<String> evidence = new ArrayList<>(candidate.evidence());
        evidence.add("JDK home=" + home);
        if (!metadata.vendor().isBlank()) evidence.add("java.vendor=" + metadata.vendor());
        if (!metadata.runtimeName().isBlank()) evidence.add("java.runtime.name=" + metadata.runtimeName());
        Map<String, String> provided = new LinkedHashMap<>(candidate.providedTokens());
        Map<String, String> observed = new LinkedHashMap<>();
        putIfPresent(observed, "version", metadata.javaVersion());
        putIfPresent(observed, "vendor", metadata.vendor());
        putIfPresent(observed, "vendor.version", metadata.vendorVersion());
        putIfPresent(observed, "runtime.name", metadata.runtimeName());
        putIfPresent(observed, "runtime.version", metadata.runtimeVersion());
        observed.put("current", Boolean.toString(current));
        return Optional.of(new JavaToolchain(id, home, java, javac, metadata.feature(),
                metadata.runtimeVersion(), candidate.origin(), evidence, current,
                metadata.vendor(), metadata.vendorVersion(), metadata.runtimeName(), metadata.implementation(),
                provided, observed, candidate.environmentNames()));
    }

    private static void putIfPresent(Map<String, String> target, String key, String value) {
        if (value != null && !value.isBlank()) target.put(key, value.strip());
    }

    private static DocumentBuilderFactory secureXmlFactory() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory;
    }

    private static Element firstChild(Element parent, String name) {
        if (parent == null) return null;
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child && name.equals(child.getTagName())) return child;
        }
        return null;
    }

    private static String childText(Element parent, String name) {
        Element child = firstChild(parent, name);
        return child == null || child.getTextContent() == null ? "" : child.getTextContent().strip();
    }

    private static Path normalizeHome(Path raw) {
        Path normalized = raw.toAbsolutePath().normalize();
        if (normalized.getFileName() != null && normalized.getFileName().toString().equalsIgnoreCase("jre")
                && normalized.getParent() != null && Files.isDirectory(normalized.getParent().resolve("bin"))) {
            normalized = normalized.getParent();
        }
        try {
            return normalized.toRealPath();
        } catch (IOException ignored) {
            return normalized;
        }
    }

    private static boolean sameHome(Path left, Path right) {
        return normalizeHome(left).equals(normalizeHome(right));
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private record Candidate(Path home, JavaToolchainOrigin origin, List<String> evidence,
                             Map<String, String> providedTokens, Set<String> environmentNames) {}
    private record LabeledPath(String label, Path path) {}
    private record ConfiguredCandidate(String label, Path path, Map<String, String> tokens) {}
}
