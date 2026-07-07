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

final class JavaCompatibilityEvidenceDetector extends CompatibilityDetectionSupport {
    protected static final Pattern GRADLE_JAVA_TOOLCHAIN = Pattern.compile(
            "(?s)(?:JavaLanguageVersion\\.of\\s*\\(|jvmToolchain\\s*\\()\\s*(\\d{1,3})\\s*\\)");
    protected static final Pattern GRADLE_SOURCE_COMPATIBILITY_ENUM = Pattern.compile(
            "sourceCompatibility\\s*=\\s*JavaVersion\\.VERSION_(\\d+(?:_\\d+)*)");
    protected static final Pattern GRADLE_SOURCE_COMPATIBILITY_TEXT = Pattern.compile(
            "sourceCompatibility\\s*=\\s*['\"](\\d+(?:\\.\\d+)*)['\"]");
    protected static final Pattern GRADLE_SPRING_PLUGIN = Pattern.compile(
            "id\\s*\\(?\\s*['\"]org\\.springframework\\.boot['\"]\\s*\\)?\\s*version\\s*['\"]([^'\"]+)['\"]");
    protected static final Pattern GRADLE_COORDINATE = Pattern.compile(
            "['\"]([^'\"]+):([^'\"]+):([^'\"]+)['\"]");
    protected static final Pattern GRADLE_PLUGIN_ALIAS = Pattern.compile(
            "alias\\s*\\(\\s*libs\\.plugins\\.([A-Za-z0-9_.-]+)\\s*\\)");
    protected static final Pattern GRADLE_LIBRARY_ALIAS = Pattern.compile(
            "(?<![A-Za-z0-9_.])libs\\.([A-Za-z0-9_.-]+)");
    protected static final Pattern GRADLE_JAVA_VERSION_ALIAS = Pattern.compile(
            "(?s)JavaLanguageVersion\\.of\\s*\\([^)]*?libs\\.versions\\.([A-Za-z0-9_.-]+)\\.get\\s*\\(\\)");
    protected static void detectJava(Path moduleRoot, Path projectRoot, CompatibilityDetectionAccumulator accumulator) {
        detectMavenHierarchy(moduleRoot.resolve("pom.xml"), projectRoot, accumulator);
        Optional<GradleVersionCatalog> catalog = findGradleVersionCatalog(moduleRoot, projectRoot, accumulator);
        readIfExists(moduleRoot.resolve("build.gradle"), accumulator, text -> {
            detectGradle(text, accumulator);
            catalog.ifPresent(value -> detectGradleCatalogAliases(text, value, accumulator));
        });
        readIfExists(moduleRoot.resolve("build.gradle.kts"), accumulator, text -> {
            detectGradle(text, accumulator);
            catalog.ifPresent(value -> detectGradleCatalogAliases(text, value, accumulator));
        });
    }

    protected static void detectMavenHierarchy(
            Path pomPath,
            Path projectRoot,
            CompatibilityDetectionAccumulator accumulator
    ) {
        if (!Files.isRegularFile(pomPath)) {
            return;
        }
        List<MavenPomDescriptor> chain = new ArrayList<>();
        loadMavenPomChain(pomPath, projectRoot, accumulator, new LinkedHashSet<>(), chain);
        Map<String, String> inheritedProperties = new LinkedHashMap<>();
        for (int index = 0; index < chain.size(); index++) {
            MavenPomDescriptor item = chain.get(index);
            boolean inherited = index < chain.size() - 1;
            detectMaven(item.descriptor(), accumulator, inheritedProperties, inherited);
            inheritedProperties.putAll(mavenProperties(item.project()));
        }
    }

    protected static void loadMavenPomChain(
            Path pomPath,
            Path projectRoot,
            CompatibilityDetectionAccumulator accumulator,
            Set<Path> visited,
            List<MavenPomDescriptor> chain
    ) {
        Path normalizedPom = pomPath.toAbsolutePath().normalize();
        Path boundary = projectRoot.toAbsolutePath().normalize();
        if (!normalizedPom.startsWith(boundary) || !Files.isRegularFile(normalizedPom) || !visited.add(normalizedPom)) {
            return;
        }
        try {
            DescriptorText descriptor = DescriptorText.read(normalizedPom);
            Document document = parseXml(descriptor.content());
            Element project = document.getDocumentElement();
            Element parent = directChild(project, "parent");
            Path parentPom = localMavenParentPath(normalizedPom, parent);
            if (parentPom != null && parentPom.startsWith(boundary) && Files.isRegularFile(parentPom)) {
                loadMavenPomChain(parentPom, projectRoot, accumulator, visited, chain);
            }
            chain.add(new MavenPomDescriptor(descriptor, project));
        } catch (Exception exception) {
            accumulator.warn("No se pudo interpretar " + normalizedPom + " como POM XML: " + exception.getMessage());
        }
    }

    protected static Path localMavenParentPath(Path pomPath, Element parent) {
        if (parent == null) {
            return null;
        }
        Element relativePath = directChild(parent, "relativePath");
        String raw;
        if (relativePath == null) {
            raw = "../pom.xml";
        } else {
            raw = relativePath.getTextContent().strip();
            if (raw.isBlank()) {
                return null;
            }
        }
        Path candidate = pomPath.getParent().resolve(raw).normalize();
        return Files.isDirectory(candidate) ? candidate.resolve("pom.xml").normalize() : candidate;
    }

    protected static void detectMaven(
            DescriptorText descriptor,
            CompatibilityDetectionAccumulator accumulator,
            Map<String, String> inheritedProperties,
            boolean inherited
    ) {
        try {
            Document document = parseXml(descriptor.content());
            Element project = document.getDocumentElement();
            Map<String, String> localProperties = mavenProperties(project);
            Map<String, String> properties = new LinkedHashMap<>(inheritedProperties == null ? Map.of() : inheritedProperties);
            properties.putAll(localProperties);
            CompatibilityEvidenceKind evidenceKind = inherited
                    ? CompatibilityEvidenceKind.INHERITED_DESCRIPTOR
                    : CompatibilityEvidenceKind.BUILD_DESCRIPTOR;

            firstNonBlank(
                    resolveProperty(localProperties.get("maven.compiler.release"), properties),
                    resolveProperty(localProperties.get("java.version"), properties),
                    resolveProperty(localProperties.get("maven.compiler.source"), properties),
                    resolveProperty(localProperties.get("maven.compiler.target"), properties)
            ).ifPresent(version -> {
                String normalizedJava = normalizeJavaVersion(version);
                ParsedCodeConfidence confidence = mavenConfidence(normalizedJava, inherited);
                accumulator.add(
                        SourceCompatibilityTechnologies.JAVA,
                        normalizedJava,
                        confidence,
                        descriptor.evidence(evidenceKind, "maven.java", version, confidence, version)
                );
            });

            Element parent = directChild(project, "parent");
            if (parent != null) {
                String groupId = resolveProperty(childText(parent, "groupId"), properties);
                String artifactId = resolveProperty(childText(parent, "artifactId"), properties);
                String version = resolveProperty(childText(parent, "version"), properties);
                if ("org.springframework.boot".equals(groupId)
                        && "spring-boot-starter-parent".equals(artifactId)) {
                    ParsedCodeConfidence confidence = mavenConfidence(version, inherited);
                    accumulator.add(
                            SourceCompatibilityTechnologies.SPRING_BOOT,
                            version,
                            confidence,
                            descriptor.evidence(evidenceKind, "maven.parent.spring-boot", version, confidence, artifactId)
                    );
                }
            }

            for (Element plugin : descendants(project, "plugin")) {
                String groupId = resolveProperty(childText(plugin, "groupId"), properties);
                String artifactId = resolveProperty(childText(plugin, "artifactId"), properties);
                String version = resolveProperty(childText(plugin, "version"), properties);
                if ("spring-boot-maven-plugin".equals(artifactId)
                        && (groupId.isBlank() || "org.springframework.boot".equals(groupId))) {
                    ParsedCodeConfidence confidence = mavenConfidence(version, inherited);
                    accumulator.add(SourceCompatibilityTechnologies.SPRING_BOOT, version, confidence,
                            descriptor.evidence(evidenceKind, "maven.plugin.spring-boot", version, confidence, artifactId));
                }
                if ("maven-compiler-plugin".equals(artifactId)) {
                    Element configuration = directChild(plugin, "configuration");
                    if (configuration != null) {
                        firstNonBlank(
                                resolveProperty(childText(configuration, "release"), properties),
                                resolveProperty(childText(configuration, "source"), properties),
                                resolveProperty(childText(configuration, "target"), properties)
                        ).ifPresent(javaVersion -> {
                            String normalizedJava = normalizeJavaVersion(javaVersion);
                            ParsedCodeConfidence confidence = mavenConfidence(normalizedJava, inherited);
                            accumulator.add(
                                    SourceCompatibilityTechnologies.JAVA,
                                    normalizedJava,
                                    confidence,
                                    descriptor.evidence(evidenceKind, "maven.compiler-plugin.java", javaVersion, confidence, artifactId)
                            );
                        });
                    }
                }
            }

            for (Element dependency : descendants(project, "dependency")) {
                String groupId = resolveProperty(childText(dependency, "groupId"), properties);
                String artifactId = resolveProperty(childText(dependency, "artifactId"), properties);
                String version = resolveProperty(childText(dependency, "version"), properties);
                detectJavaDependency(descriptor, accumulator, groupId, artifactId, version, evidenceKind, inherited);
            }
        } catch (Exception exception) {
            accumulator.warn("No se pudo interpretar " + descriptor.path() + " como POM XML: " + exception.getMessage());
        }
    }

    protected static ParsedCodeConfidence mavenConfidence(String version, boolean inherited) {
        return numericConfidence(version,
                inherited ? ParsedCodeConfidence.MEDIUM : ParsedCodeConfidence.HIGH,
                inherited ? ParsedCodeConfidence.LOW : ParsedCodeConfidence.MEDIUM);
    }

    protected static void detectJavaDependency(
            DescriptorText descriptor,
            CompatibilityDetectionAccumulator accumulator,
            String groupId,
            String artifactId,
            String version
    ) {
        detectJavaDependency(descriptor, accumulator, groupId, artifactId, version,
                CompatibilityEvidenceKind.BUILD_DESCRIPTOR, false);
    }

    protected static void detectJavaDependency(
            DescriptorText descriptor,
            CompatibilityDetectionAccumulator accumulator,
            String groupId,
            String artifactId,
            String version,
            CompatibilityEvidenceKind evidenceKind,
            boolean inherited
    ) {
        ParsedCodeConfidence confidence = numericConfidence(version,
                inherited ? ParsedCodeConfidence.MEDIUM : ParsedCodeConfidence.HIGH,
                inherited ? ParsedCodeConfidence.LOW : ParsedCodeConfidence.MEDIUM);
        if ("org.projectlombok".equals(groupId) && "lombok".equals(artifactId)) {
            accumulator.add(SourceCompatibilityTechnologies.LOMBOK, version, confidence,
                    descriptor.evidence(evidenceKind, "dependency.lombok", version, confidence, artifactId));
        }
        if (("jakarta.persistence".equals(groupId) && "jakarta.persistence-api".equals(artifactId))
                || ("javax.persistence".equals(groupId) && "javax.persistence-api".equals(artifactId))) {
            accumulator.add(SourceCompatibilityTechnologies.JPA, version, confidence,
                    descriptor.evidence(evidenceKind, "dependency.persistence", version, confidence, artifactId));
        }
        if ("org.springframework.boot".equals(groupId) && "spring-boot-starter-data-jpa".equals(artifactId)) {
            ParsedCodeConfidence jpaConfidence = inherited ? ParsedCodeConfidence.LOW : ParsedCodeConfidence.MEDIUM;
            accumulator.add(SourceCompatibilityTechnologies.JPA, version, jpaConfidence,
                    descriptor.evidence(evidenceKind, "dependency.spring-data-jpa", version, jpaConfidence, artifactId));
        }
        if ("org.springframework.boot".equals(groupId) && "spring-boot-dependencies".equals(artifactId)) {
            accumulator.add(SourceCompatibilityTechnologies.SPRING_BOOT, version, confidence,
                    descriptor.evidence(evidenceKind, "bom.spring-boot", version, confidence, artifactId));
        }
    }

    protected static void detectGradle(DescriptorText descriptor, CompatibilityDetectionAccumulator accumulator) {
        matchAll(GRADLE_JAVA_TOOLCHAIN, descriptor.content(), matcher -> {
            String observed = matcher.group(1);
            String version = normalizeJavaVersion(observed);
            accumulator.add(SourceCompatibilityTechnologies.JAVA, version, ParsedCodeConfidence.HIGH,
                    descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                            "gradle.java.toolchain", observed, ParsedCodeConfidence.HIGH, matcher.group()));
        });
        matchAll(GRADLE_SOURCE_COMPATIBILITY_ENUM, descriptor.content(), matcher -> {
            String observed = matcher.group(1).replace('_', '.');
            String version = normalizeJavaVersion(observed);
            accumulator.add(SourceCompatibilityTechnologies.JAVA, version, ParsedCodeConfidence.HIGH,
                    descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                            "gradle.java.sourceCompatibility", observed, ParsedCodeConfidence.HIGH, matcher.group()));
        });
        matchAll(GRADLE_SOURCE_COMPATIBILITY_TEXT, descriptor.content(), matcher -> {
            String observed = matcher.group(1);
            String version = normalizeJavaVersion(observed);
            accumulator.add(SourceCompatibilityTechnologies.JAVA, version, ParsedCodeConfidence.HIGH,
                    descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                            "gradle.java.sourceCompatibility", observed, ParsedCodeConfidence.HIGH, matcher.group()));
        });
        matchAll(GRADLE_SPRING_PLUGIN, descriptor.content(), matcher -> {
            String version = matcher.group(1).strip();
            accumulator.add(SourceCompatibilityTechnologies.SPRING_BOOT, version,
                    numericConfidence(version, ParsedCodeConfidence.HIGH, ParsedCodeConfidence.MEDIUM),
                    descriptor.evidence(CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                            "gradle.plugin.spring-boot", version,
                            numericConfidence(version, ParsedCodeConfidence.HIGH, ParsedCodeConfidence.MEDIUM), matcher.group()));
        });
        matchAll(GRADLE_COORDINATE, descriptor.content(), matcher -> {
            String groupId = matcher.group(1);
            String artifactId = matcher.group(2);
            String version = matcher.group(3);
            detectJavaDependency(descriptor, accumulator, groupId, artifactId, version);
        });
    }


    protected static Optional<GradleVersionCatalog> findGradleVersionCatalog(
            Path moduleRoot,
            Path projectRoot,
            CompatibilityDetectionAccumulator accumulator
    ) {
        Path module = moduleRoot.toAbsolutePath().normalize();
        Path boundary = projectRoot.toAbsolutePath().normalize();
        if (!module.startsWith(boundary)) {
            return Optional.empty();
        }
        Path current = module;
        while (current != null && current.startsWith(boundary)) {
            Path catalogPath = current.resolve("gradle").resolve("libs.versions.toml");
            if (Files.isRegularFile(catalogPath)) {
                try {
                    return GradleVersionCatalog.read(catalogPath);
                } catch (IOException exception) {
                    accumulator.warn("No se pudo leer el catálogo Gradle " + catalogPath + ": " + exception.getMessage());
                    return Optional.empty();
                }
            }
            if (current.equals(boundary)) {
                break;
            }
            current = current.getParent();
        }
        return Optional.empty();
    }

    protected static void detectGradleCatalogAliases(
            DescriptorText buildDescriptor,
            GradleVersionCatalog catalog,
            CompatibilityDetectionAccumulator accumulator
    ) {
        matchAll(GRADLE_PLUGIN_ALIAS, buildDescriptor.content(), matcher -> {
            String accessor = matcher.group(1);
            catalog.plugin(accessor).ifPresent(plugin -> {
                if (!"org.springframework.boot".equals(plugin.id())) {
                    return;
                }
                String version = plugin.version();
                ParsedCodeConfidence confidence = numericConfidence(
                        version, ParsedCodeConfidence.HIGH, ParsedCodeConfidence.MEDIUM);
                accumulator.add(SourceCompatibilityTechnologies.SPRING_BOOT, version, confidence,
                        catalog.descriptor().evidence(
                                CompatibilityEvidenceKind.BUILD_CATALOG,
                                "gradle.catalog.plugin." + plugin.alias(),
                                version,
                                confidence,
                                plugin.alias()));
                accumulator.add(SourceCompatibilityTechnologies.SPRING_BOOT, version, confidence,
                        buildDescriptor.evidence(
                                CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                "gradle.alias.plugin." + plugin.alias(),
                                matcher.group(),
                                confidence,
                                matcher.group()));
            });
        });

        matchAll(GRADLE_JAVA_VERSION_ALIAS, buildDescriptor.content(), matcher -> {
            String accessor = matcher.group(1);
            catalog.version(accessor).ifPresent(version -> {
                String normalized = normalizeJavaVersion(version);
                ParsedCodeConfidence confidence = numericConfidence(
                        normalized, ParsedCodeConfidence.HIGH, ParsedCodeConfidence.MEDIUM);
                accumulator.add(SourceCompatibilityTechnologies.JAVA, normalized, confidence,
                        catalog.descriptor().evidence(
                                CompatibilityEvidenceKind.BUILD_CATALOG,
                                "gradle.catalog.version." + accessor,
                                version,
                                confidence,
                                accessor));
                accumulator.add(SourceCompatibilityTechnologies.JAVA, normalized, confidence,
                        buildDescriptor.evidence(
                                CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                "gradle.alias.java-version." + accessor,
                                matcher.group(),
                                confidence,
                                matcher.group()));
            });
        });

        matchAll(GRADLE_LIBRARY_ALIAS, buildDescriptor.content(), matcher -> {
            String accessor = matcher.group(1);
            if (accessor.startsWith("plugins.") || accessor.startsWith("versions.") || accessor.startsWith("bundles.")) {
                return;
            }
            catalog.library(accessor).ifPresent(library -> {
                String version = library.version();
                detectJavaDependency(
                        catalog.descriptor(), accumulator, library.group(), library.name(), version,
                        CompatibilityEvidenceKind.BUILD_CATALOG, false);
                CompatibilityTechnology technology = javaTechnology(library.group(), library.name());
                if (technology != null) {
                    ParsedCodeConfidence confidence = numericConfidence(
                            version, ParsedCodeConfidence.HIGH, ParsedCodeConfidence.MEDIUM);
                    accumulator.add(technology, version, confidence,
                            buildDescriptor.evidence(
                                    CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                                    "gradle.alias.library." + library.alias(),
                                    matcher.group(),
                                    confidence,
                                    matcher.group()));
                }
            });
        });
    }

    protected static CompatibilityTechnology javaTechnology(String groupId, String artifactId) {
        if ("org.projectlombok".equals(groupId) && "lombok".equals(artifactId)) {
            return SourceCompatibilityTechnologies.LOMBOK;
        }
        if (("jakarta.persistence".equals(groupId) && "jakarta.persistence-api".equals(artifactId))
                || ("javax.persistence".equals(groupId) && "javax.persistence-api".equals(artifactId))
                || ("org.springframework.boot".equals(groupId) && "spring-boot-starter-data-jpa".equals(artifactId))) {
            return SourceCompatibilityTechnologies.JPA;
        }
        if ("org.springframework.boot".equals(groupId) && "spring-boot-dependencies".equals(artifactId)) {
            return SourceCompatibilityTechnologies.SPRING_BOOT;
        }
        return null;
    }

    // ---------------------------------------------------------------------
    // TypeScript / Angular / npm ecosystem
    // ---------------------------------------------------------------------


    protected record MavenPomDescriptor(DescriptorText descriptor, Element project) {
    }
}
