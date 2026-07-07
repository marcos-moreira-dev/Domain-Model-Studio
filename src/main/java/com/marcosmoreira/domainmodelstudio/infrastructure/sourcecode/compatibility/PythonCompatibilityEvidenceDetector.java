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

final class PythonCompatibilityEvidenceDetector extends CompatibilityDetectionSupport {
    protected static final Pattern PYTHON_RUNTIME = Pattern.compile("(?i)^(?:python-)?(\\d+(?:\\.\\d+){1,4})$");
    protected static final Pattern REQUIREMENT = Pattern.compile(
            "(?i)^\\s*([A-Za-z0-9_.-]+)\\s*(?:\\[[^]]*])?\\s*([<>=!~^]{1,3}\\s*[^;\\s#]+)?");
    protected static final Pattern TOML_ASSIGNMENT = Pattern.compile("^\\s*([A-Za-z0-9_.-]+)\\s*=\\s*(['\"])(.*?)\\2\\s*(?:#.*)?$");
    protected static final Pattern LOCK_PACKAGE_BLOCK = Pattern.compile(
            "(?ms)^\\s*\\[\\[package]]\\s*$.*?^\\s*name\\s*=\\s*['\"]([^'\"]+)['\"]\\s*$.*?^\\s*version\\s*=\\s*['\"]([^'\"]+)['\"]\\s*$");

    protected static final Map<String, CompatibilityTechnology> PYTHON_TECHNOLOGIES = Map.of(
            "fastapi", SourceCompatibilityTechnologies.FASTAPI,
            "pydantic", SourceCompatibilityTechnologies.PYDANTIC,
            "django", SourceCompatibilityTechnologies.DJANGO,
            "sqlalchemy", SourceCompatibilityTechnologies.SQLALCHEMY
    );

    protected static void detectPython(Path moduleRoot, Path projectRoot, CompatibilityDetectionAccumulator accumulator) {
        Path descriptorRoot = nearestPythonDescriptorRoot(moduleRoot, projectRoot);
        detectPythonAt(descriptorRoot, accumulator);
        if (!descriptorRoot.equals(moduleRoot.toAbsolutePath().normalize())) {
            // Permite overrides locales dentro del import root sin duplicar las evidencias
            // del descriptor padre (caso típico project/src).
            detectPythonRuntimeOverridesAt(moduleRoot.toAbsolutePath().normalize(), accumulator);
        }
    }

    private static void detectPythonAt(Path moduleRoot, CompatibilityDetectionAccumulator accumulator) {
        readIfExists(moduleRoot.resolve(".python-version"), accumulator, text -> detectPythonVersionFile(text, accumulator));
        readIfExists(moduleRoot.resolve("runtime.txt"), accumulator, text -> detectPythonRuntimeFile(text, accumulator));
        readIfExists(moduleRoot.resolve("poetry.lock"), accumulator, text -> detectPoetryLock(text, accumulator));
        readIfExists(moduleRoot.resolve("pyproject.toml"), accumulator, text -> detectPyproject(text, accumulator));
        readIfExists(moduleRoot.resolve("requirements.txt"), accumulator, text -> detectRequirements(text, accumulator));
        readIfExists(moduleRoot.resolve("Pipfile"), accumulator, text -> detectPipfile(text, accumulator));
        readIfExists(moduleRoot.resolve("setup.cfg"), accumulator, text -> detectSetupCfgPythonRequires(text, accumulator));
    }

    private static void detectPythonRuntimeOverridesAt(Path moduleRoot, CompatibilityDetectionAccumulator accumulator) {
        readIfExists(moduleRoot.resolve(".python-version"), accumulator, text -> detectPythonVersionFile(text, accumulator));
        readIfExists(moduleRoot.resolve("runtime.txt"), accumulator, text -> detectPythonRuntimeFile(text, accumulator));
    }

    private static Path nearestPythonDescriptorRoot(Path moduleRoot, Path projectRoot) {
        Path current = moduleRoot.toAbsolutePath().normalize();
        Path boundary = projectRoot == null ? current : projectRoot.toAbsolutePath().normalize();
        while (current != null && current.startsWith(boundary)) {
            if (hasPythonDescriptor(current)) {
                return current;
            }
            if (current.equals(boundary)) {
                break;
            }
            current = current.getParent();
        }
        return moduleRoot.toAbsolutePath().normalize();
    }

    private static boolean hasPythonDescriptor(Path directory) {
        return Files.isRegularFile(directory.resolve("pyproject.toml"))
                || Files.isRegularFile(directory.resolve("setup.cfg"))
                || Files.isRegularFile(directory.resolve("setup.py"))
                || Files.isRegularFile(directory.resolve("requirements.txt"))
                || Files.isRegularFile(directory.resolve("Pipfile"))
                || Files.isRegularFile(directory.resolve("poetry.lock"));
    }

    private static void detectSetupCfgPythonRequires(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        String section = "";
        for (String raw : descriptor.lines()) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip().toLowerCase(Locale.ROOT);
                continue;
            }
            if ("options".equals(section) && line.toLowerCase(Locale.ROOT).startsWith("python_requires")) {
                int equals = line.indexOf('=');
                if (equals >= 0) {
                    String version = line.substring(equals + 1).strip();
                    if (!version.isBlank()) {
                        accumulator.add(SourceCompatibilityTechnologies.PYTHON, version, ParsedCodeConfidence.MEDIUM,
                                descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                        "setup.cfg.python_requires", version, ParsedCodeConfidence.MEDIUM, raw.strip()));
                    }
                }
            }
        }
    }

    protected static void detectPythonVersionFile(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        String first = descriptor.lines().stream()
                .map(String::strip)
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .findFirst().orElse("");
        Matcher matcher = PYTHON_RUNTIME.matcher(first);
        if (matcher.matches()) {
            String version = matcher.group(1);
            accumulator.add(SourceCompatibilityTechnologies.PYTHON, version, ParsedCodeConfidence.HIGH,
                    descriptor.evidence(CompatibilityEvidenceKind.RUNTIME_FILE,
                            "python.runtime.pin", version, ParsedCodeConfidence.HIGH, first));
        } else if (!first.isBlank()) {
            accumulator.add(SourceCompatibilityTechnologies.PYTHON, first, ParsedCodeConfidence.MEDIUM,
                    descriptor.evidence(CompatibilityEvidenceKind.RUNTIME_FILE,
                            "python.runtime.constraint", first, ParsedCodeConfidence.MEDIUM, first));
        }
    }

    protected static void detectPythonRuntimeFile(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        detectPythonVersionFile(descriptor, accumulator);
    }

    protected static void detectPyproject(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        String section = "";
        boolean inProjectDependencies = false;
        for (int index = 0; index < descriptor.lines().size(); index++) {
            String raw = descriptor.lines().get(index);
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip().toLowerCase(Locale.ROOT);
                inProjectDependencies = false;
                continue;
            }

            if ("project".equals(section) && line.startsWith("requires-python")) {
                assignmentValue(line).ifPresent(version -> accumulator.add(
                        SourceCompatibilityTechnologies.PYTHON, version, ParsedCodeConfidence.MEDIUM,
                        descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                "pyproject.project.requires-python", version, ParsedCodeConfidence.MEDIUM, "requires-python")));
            }
            if ("tool.poetry.dependencies".equals(section)) {
                Matcher assignment = TOML_ASSIGNMENT.matcher(raw);
                if (assignment.matches()) {
                    String name = assignment.group(1).toLowerCase(Locale.ROOT);
                    String version = assignment.group(3).strip();
                    if ("python".equals(name)) {
                        accumulator.add(SourceCompatibilityTechnologies.PYTHON, version, ParsedCodeConfidence.MEDIUM,
                                descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                        "pyproject.poetry.python", version, ParsedCodeConfidence.MEDIUM, raw.strip()));
                    } else {
                        CompatibilityTechnology technology = pythonTechnology(name);
                        if (technology != null) {
                            accumulator.add(technology, version, ParsedCodeConfidence.MEDIUM,
                                    descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                            "pyproject.poetry." + name, version, ParsedCodeConfidence.MEDIUM, raw.strip()));
                        }
                    }
                }
            }

            if ("project".equals(section) && line.startsWith("dependencies") && line.contains("[")) {
                inProjectDependencies = true;
            }
            if (inProjectDependencies) {
                detectPythonDependenciesInsideText(raw, descriptor, accumulator, "pyproject.project.dependencies");
                if (line.contains("]")) {
                    inProjectDependencies = false;
                }
            }
        }
    }

    protected static void detectRequirements(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        for (String raw : descriptor.lines()) {
            String line = raw.strip();
            if (line.isBlank() || line.startsWith("#") || line.startsWith("-") || line.startsWith("http")) {
                continue;
            }
            Matcher matcher = REQUIREMENT.matcher(line);
            if (!matcher.find()) {
                continue;
            }
            String name = normalizePythonPackage(matcher.group(1));
            CompatibilityTechnology technology = pythonTechnology(name);
            if (technology == null) {
                continue;
            }
            String observedVersion = matcher.group(2) == null ? "" : cleanPythonSpecifier(matcher.group(2));
            String version = normalizePythonDetectedVersion(observedVersion);
            accumulator.add(technology, version, ParsedCodeConfidence.MEDIUM,
                    descriptor.evidence(CompatibilityEvidenceKind.CONFIG_FILE,
                            "requirements." + name, observedVersion, ParsedCodeConfidence.MEDIUM, raw.strip()));
        }
    }

    protected static void detectPipfile(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        String section = "";
        for (String raw : descriptor.lines()) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip().toLowerCase(Locale.ROOT);
                continue;
            }
            if ("requires".equals(section) && line.toLowerCase(Locale.ROOT).startsWith("python_version")) {
                assignmentValue(line).ifPresent(version -> accumulator.add(
                        SourceCompatibilityTechnologies.PYTHON, version, ParsedCodeConfidence.HIGH,
                        descriptor.evidence(CompatibilityEvidenceKind.RUNTIME_FILE,
                                "pipfile.requires.python_version", version, ParsedCodeConfidence.HIGH, raw.strip())));
            }
            if ("packages".equals(section) || "dev-packages".equals(section)) {
                Matcher assignment = TOML_ASSIGNMENT.matcher(raw);
                if (assignment.matches()) {
                    String name = normalizePythonPackage(assignment.group(1));
                    CompatibilityTechnology technology = pythonTechnology(name);
                    if (technology != null) {
                        String version = assignment.group(3).strip();
                        accumulator.add(technology, version, ParsedCodeConfidence.MEDIUM,
                                descriptor.evidence(CompatibilityEvidenceKind.CONFIG_FILE,
                                        "pipfile." + section + "." + name, version,
                                        ParsedCodeConfidence.MEDIUM, raw.strip()));
                    }
                }
            }
        }
    }

    protected static void detectPoetryLock(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        Matcher matcher = LOCK_PACKAGE_BLOCK.matcher(descriptor.content());
        while (matcher.find()) {
            String name = normalizePythonPackage(matcher.group(1));
            CompatibilityTechnology technology = pythonTechnology(name);
            if (technology == null) {
                continue;
            }
            String version = matcher.group(2).strip();
            accumulator.add(technology, version, ParsedCodeConfidence.HIGH,
                    descriptor.evidence(CompatibilityEvidenceKind.LOCK_FILE,
                            "poetry.lock." + name, version, ParsedCodeConfidence.HIGH, matcher.group(1)));
        }
    }

    protected static void detectPythonDependenciesInsideText(
            String raw,
            DescriptorText descriptor,
            CompatibilityDetectionAccumulator accumulator,
            String keyPrefix
    ) {
        String source = raw == null ? "" : raw;
        for (Map.Entry<String, CompatibilityTechnology> technology : PYTHON_TECHNOLOGIES.entrySet()) {
            Pattern dependency = Pattern.compile(
                    "(?i)(?<![A-Za-z0-9_.-])" + Pattern.quote(technology.getKey())
                            + "(?:\\[[^]]*])?\\s*([<>=!~^]{1,3}\\s*[^\\s,\\]\"']+)?");
            Matcher matcher = dependency.matcher(source);
            if (!matcher.find()) {
                continue;
            }
            String observedVersion = matcher.group(1) == null ? "" : cleanPythonSpecifier(matcher.group(1));
            String version = normalizePythonDetectedVersion(observedVersion);
            accumulator.add(technology.getValue(), version, ParsedCodeConfidence.MEDIUM,
                    descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                            keyPrefix + "." + technology.getKey(), observedVersion,
                            ParsedCodeConfidence.MEDIUM, technology.getKey()));
        }
    }

    // ---------------------------------------------------------------------
    // IO / parsing helpers
    // ---------------------------------------------------------------------

    protected static String normalizePythonDetectedVersion(String raw) {
        String normalized = cleanPythonSpecifier(raw);
        if (normalized.startsWith("===") && CompatibilityVersion.parse(normalized.substring(3)).isPresent()) {
            return normalized.substring(3);
        }
        if (normalized.startsWith("==") && CompatibilityVersion.parse(normalized.substring(2)).isPresent()) {
            return normalized.substring(2);
        }
        return normalized;
    }

    protected static CompatibilityTechnology pythonTechnology(String rawName) {
        return PYTHON_TECHNOLOGIES.get(normalizePythonPackage(rawName));
    }

    protected static String normalizePythonPackage(String rawName) {
        return rawName == null ? "" : rawName.strip().toLowerCase(Locale.ROOT).replace('_', '-');
    }

}
