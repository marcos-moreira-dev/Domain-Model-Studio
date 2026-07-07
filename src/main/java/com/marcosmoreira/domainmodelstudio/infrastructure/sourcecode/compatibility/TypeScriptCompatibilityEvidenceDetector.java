package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityTechnology;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileDetectorPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.io.IOException;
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
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class TypeScriptCompatibilityEvidenceDetector extends CompatibilityDetectionSupport {
    protected static final Pattern NUMERIC_VERSION = Pattern.compile("(?i)^v?\\d+(?:\\.\\d+){0,5}$");
    protected static final Map<String, CompatibilityTechnology> NPM_TECHNOLOGIES = Map.of(
            "typescript", SourceCompatibilityTechnologies.TYPESCRIPT,
            "@angular/core", SourceCompatibilityTechnologies.ANGULAR,
            "rxjs", SourceCompatibilityTechnologies.RXJS
    );
    protected static void detectTypeScript(
            Path moduleRoot,
            Path projectRoot,
            CompatibilityDetectionAccumulator accumulator
    ) {
        readJsonIfExists(moduleRoot.resolve("package-lock.json"), accumulator,
                (text, root) -> detectPackageLock(text, root, accumulator));
        readJsonIfExists(moduleRoot.resolve("npm-shrinkwrap.json"), accumulator,
                (text, root) -> detectPackageLock(text, root, accumulator));
        readIfExists(moduleRoot.resolve("pnpm-lock.yaml"), accumulator, text -> detectPnpmLock(text, accumulator));
        readIfExists(moduleRoot.resolve("yarn.lock"), accumulator, text -> detectYarnLock(text, accumulator));
        readJsonIfExists(moduleRoot.resolve("package.json"), accumulator,
                (text, root) -> detectPackageJson(text, root, accumulator));

        for (WorkspaceDescriptorResolver.WorkspaceContext workspace
                : WorkspaceDescriptorResolver.find(moduleRoot, projectRoot, accumulator::warn)) {
            detectWorkspaceContext(workspace, accumulator);
        }

        Path angularJson = moduleRoot.resolve("angular.json");
        if (Files.isRegularFile(angularJson) && accumulator.selection(SourceCompatibilityTechnologies.ANGULAR).isEmpty()) {
            try {
                DescriptorText descriptor = DescriptorText.read(angularJson);
                accumulator.add(SourceCompatibilityTechnologies.ANGULAR, "", ParsedCodeConfidence.LOW,
                        descriptor.evidence(CompatibilityEvidenceKind.CONFIG_FILE,
                                "angular.workspace", "present", ParsedCodeConfidence.LOW, "{"));
            } catch (IOException exception) {
                accumulator.warn("No se pudo leer " + angularJson + ": " + exception.getMessage());
            }
        }
    }

    protected static void detectWorkspaceContext(
            WorkspaceDescriptorResolver.WorkspaceContext workspace,
            CompatibilityDetectionAccumulator accumulator
    ) {
        if (workspace.packageJson() != null) {
            try {
                Map<String, Object> root = MinimalJsonParser.object(MinimalJsonParser.parse(workspace.packageJson().content()));
                detectPackageJson(
                        workspace.packageJson(), root, accumulator,
                        CompatibilityEvidenceKind.WORKSPACE_DESCRIPTOR,
                        ParsedCodeConfidence.MEDIUM,
                        ParsedCodeConfidence.LOW);
            } catch (RuntimeException exception) {
                accumulator.warn("No se pudo interpretar " + workspace.packageJson().path()
                        + " como package.json de workspace: " + exception.getMessage());
            }
        }

        Path root = workspace.root();
        readJsonIfExists(root.resolve("package-lock.json"), accumulator,
                (descriptor, json) -> detectPackageLockForWorkspace(
                        descriptor, json, workspace.relativeModulePath(), accumulator));
        readJsonIfExists(root.resolve("npm-shrinkwrap.json"), accumulator,
                (descriptor, json) -> detectPackageLockForWorkspace(
                        descriptor, json, workspace.relativeModulePath(), accumulator));
        readIfExists(root.resolve("pnpm-lock.yaml"), accumulator,
                descriptor -> detectPnpmLockForWorkspace(
                        descriptor, workspace.relativeModulePath(), accumulator));
        readIfExists(root.resolve("yarn.lock"), accumulator, descriptor -> detectYarnLock(descriptor, accumulator));
    }

    protected static void detectPackageJson(
            DescriptorText descriptor,
            Map<String, Object> root,
            CompatibilityDetectionAccumulator accumulator
    ) {
        detectPackageJson(
                descriptor, root, accumulator,
                CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                ParsedCodeConfidence.HIGH,
                ParsedCodeConfidence.MEDIUM);
    }

    protected static void detectPackageJson(
            DescriptorText descriptor,
            Map<String, Object> root,
            CompatibilityDetectionAccumulator accumulator,
            CompatibilityEvidenceKind evidenceKind,
            ParsedCodeConfidence exactConfidence,
            ParsedCodeConfidence rangeConfidence
    ) {
        for (String section : List.of("dependencies", "devDependencies", "peerDependencies", "optionalDependencies")) {
            Map<String, Object> dependencies = MinimalJsonParser.object(root.get(section));
            for (Map.Entry<String, CompatibilityTechnology> technology : NPM_TECHNOLOGIES.entrySet()) {
                String observed = MinimalJsonParser.string(dependencies.get(technology.getKey()));
                if (observed.isBlank()) {
                    continue;
                }
                String version = normalizeNpmSpecifier(observed);
                ParsedCodeConfidence confidence;
                if (version.isBlank()) {
                    confidence = ParsedCodeConfidence.LOW;
                } else if (NUMERIC_VERSION.matcher(version).matches()) {
                    confidence = exactConfidence;
                } else {
                    confidence = rangeConfidence;
                }
                accumulator.add(technology.getValue(), version, confidence,
                        descriptor.evidence(evidenceKind,
                                "package.json." + section + "." + technology.getKey(),
                                observed,
                                confidence,
                                technology.getKey()));
            }
        }
    }

    protected static void detectPackageLock(
            DescriptorText descriptor,
            Map<String, Object> root,
            CompatibilityDetectionAccumulator accumulator
    ) {
        Map<String, Object> packages = MinimalJsonParser.object(root.get("packages"));
        for (Map.Entry<String, CompatibilityTechnology> technology : NPM_TECHNOLOGIES.entrySet()) {
            Map<String, Object> packageEntry = MinimalJsonParser.object(packages.get("node_modules/" + technology.getKey()));
            String version = MinimalJsonParser.string(packageEntry.get("version"));
            if (!version.isBlank()) {
                accumulator.add(technology.getValue(), version, ParsedCodeConfidence.HIGH,
                        descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                                "npm.lock." + technology.getKey(), version, ParsedCodeConfidence.HIGH, technology.getKey()));
                continue;
            }

            Map<String, Object> dependencies = MinimalJsonParser.object(root.get("dependencies"));
            Map<String, Object> dependencyEntry = MinimalJsonParser.object(dependencies.get(technology.getKey()));
            version = MinimalJsonParser.string(dependencyEntry.get("version"));
            if (!version.isBlank()) {
                accumulator.add(technology.getValue(), version, ParsedCodeConfidence.HIGH,
                        descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                                "npm.lock." + technology.getKey(), version, ParsedCodeConfidence.HIGH, technology.getKey()));
            }
        }
    }

    protected static void detectPackageLockForWorkspace(
            DescriptorText descriptor,
            Map<String, Object> root,
            String relativeModulePath,
            CompatibilityDetectionAccumulator accumulator
    ) {
        Map<String, Object> packages = MinimalJsonParser.object(root.get("packages"));
        String relative = relativeModulePath == null ? "" : relativeModulePath.replace('\\', '/').replaceAll("^\\./", "");
        for (Map.Entry<String, CompatibilityTechnology> technology : NPM_TECHNOLOGIES.entrySet()) {
            List<String> candidates = new ArrayList<>();
            if (!relative.isBlank()) {
                candidates.add(relative + "/node_modules/" + technology.getKey());
            }
            candidates.add("node_modules/" + technology.getKey());
            String version = "";
            String selectedPath = "";
            for (String candidate : candidates) {
                Map<String, Object> packageEntry = MinimalJsonParser.object(packages.get(candidate));
                version = MinimalJsonParser.string(packageEntry.get("version"));
                if (!version.isBlank()) {
                    selectedPath = candidate;
                    break;
                }
            }
            if (!version.isBlank()) {
                accumulator.add(technology.getValue(), version, ParsedCodeConfidence.HIGH,
                        descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                                "npm.workspace.lock." + technology.getKey(),
                                version,
                                ParsedCodeConfidence.HIGH,
                                selectedPath));
            }
        }
    }

    protected static void detectPnpmLock(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        for (Map.Entry<String, CompatibilityTechnology> technology : NPM_TECHNOLOGIES.entrySet()) {
            String quoted = Pattern.quote(technology.getKey());
            List<Pattern> patterns = List.of(
                    Pattern.compile("(?m)^\\s{0,8}" + quoted + ":\\s*([^\\s#]+)\\s*$"),
                    Pattern.compile("(?m)^\\s{0,8}/?" + quoted + "@([^:\\s/]+)(?::|\\s|$)"),
                    Pattern.compile("(?m)^\\s{0,8}['\"]?" + quoted + "@([^'\":\\s]+)['\"]?:")
            );
            for (Pattern pattern : patterns) {
                Matcher matcher = pattern.matcher(descriptor.content());
                if (matcher.find()) {
                    String version = cleanLockVersion(matcher.group(1));
                    if (!version.isBlank()) {
                        accumulator.add(technology.getValue(), version, ParsedCodeConfidence.HIGH,
                                descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                                        "pnpm.lock." + technology.getKey(), version,
                                        ParsedCodeConfidence.HIGH, matcher.group()));
                        break;
                    }
                }
            }
        }
    }

    protected static void detectPnpmLockForWorkspace(
            DescriptorText descriptor,
            String relativeModulePath,
            CompatibilityDetectionAccumulator accumulator
    ) {
        String target = relativeModulePath == null || relativeModulePath.isBlank()
                ? "."
                : relativeModulePath.replace('\\', '/').replaceAll("^\\./", "");
        List<String> lines = descriptor.lines();
        int importersStart = -1;
        int importersEnd = lines.size();
        for (int index = 0; index < lines.size(); index++) {
            String raw = lines.get(index);
            if (leadingSpaces(raw) == 0 && "importers".equals(normalizeYamlKey(raw.strip()))) {
                importersStart = index;
                for (int nested = index + 1; nested < lines.size(); nested++) {
                    String nestedRaw = lines.get(nested);
                    if (!nestedRaw.isBlank() && leadingSpaces(nestedRaw) == 0) {
                        importersEnd = nested;
                        break;
                    }
                }
                break;
            }
        }
        if (importersStart < 0) {
            return;
        }

        int importerStart = -1;
        int importerIndent = -1;
        for (int index = importersStart + 1; index < importersEnd; index++) {
            String raw = lines.get(index);
            if (normalizeYamlKey(raw.strip()).equals(target)) {
                int indent = leadingSpaces(raw);
                if (indent >= 2) {
                    importerStart = index;
                    importerIndent = indent;
                    break;
                }
            }
        }
        if (importerStart < 0) {
            return;
        }

        int importerEnd = importersEnd;
        for (int index = importerStart + 1; index < importersEnd; index++) {
            String raw = lines.get(index);
            if (raw.isBlank()) continue;
            if (leadingSpaces(raw) <= importerIndent) {
                importerEnd = index;
                break;
            }
        }

        for (Map.Entry<String, CompatibilityTechnology> technology : NPM_TECHNOLOGIES.entrySet()) {
            for (int index = importerStart + 1; index < importerEnd; index++) {
                String raw = lines.get(index);
                String trimmed = raw.strip();
                if (!normalizeYamlKey(trimmed).equals(technology.getKey())) {
                    continue;
                }
                int dependencyIndent = leadingSpaces(raw);
                for (int nested = index + 1; nested < importerEnd; nested++) {
                    String nestedRaw = lines.get(nested);
                    if (nestedRaw.isBlank()) continue;
                    int nestedIndent = leadingSpaces(nestedRaw);
                    if (nestedIndent <= dependencyIndent) {
                        break;
                    }
                    String nestedTrimmed = nestedRaw.strip();
                    if (nestedTrimmed.startsWith("version:")) {
                        String version = cleanLockVersion(unquoteYaml(nestedTrimmed.substring("version:".length()).strip()));
                        if (!version.isBlank()) {
                            accumulator.add(technology.getValue(), version, ParsedCodeConfidence.HIGH,
                                    descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                                            "pnpm.workspace.lock." + technology.getKey(),
                                            version,
                                            ParsedCodeConfidence.HIGH,
                                            nestedRaw.strip()));
                        }
                        break;
                    }
                }
                break;
            }
        }
    }

    protected static int leadingSpaces(String value) {
        int count = 0;
        while (count < value.length() && value.charAt(count) == ' ') count++;
        return count;
    }

    protected static String normalizeYamlKey(String line) {
        String value = line == null ? "" : line.strip();
        if (!value.endsWith(":")) return "";
        return unquoteYaml(value.substring(0, value.length() - 1).strip());
    }

    protected static String unquoteYaml(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.length() >= 2 && ((normalized.startsWith("\"") && normalized.endsWith("\""))
                || (normalized.startsWith("'") && normalized.endsWith("'")))) {
            return normalized.substring(1, normalized.length() - 1);
        }
        return normalized;
    }

    protected static void detectYarnLock(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        for (Map.Entry<String, CompatibilityTechnology> technology : NPM_TECHNOLOGIES.entrySet()) {
            Pattern block = Pattern.compile(
                    "(?ms)^['\"]?" + Pattern.quote(technology.getKey()) + "@[^\\n]*?:\\s*$.*?^\\s*version\\s+['\"]([^'\"]+)['\"]\\s*$");
            Matcher matcher = block.matcher(descriptor.content());
            if (matcher.find()) {
                String version = matcher.group(1).strip();
                accumulator.add(technology.getValue(), version, ParsedCodeConfidence.HIGH,
                        descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                                "yarn.lock." + technology.getKey(), version,
                                ParsedCodeConfidence.HIGH, matcher.group(1)));
            }
        }
    }

    // ---------------------------------------------------------------------
    // Python ecosystem
    // ---------------------------------------------------------------------

}
