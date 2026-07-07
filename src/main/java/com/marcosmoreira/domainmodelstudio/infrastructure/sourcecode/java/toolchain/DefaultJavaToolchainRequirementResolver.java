package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import static com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainDescriptorSupport.*;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Resolución declarativa de requirements de toolchain Java.
 *
 * <p>Lee POMs y scripts Gradle como datos. No ejecuta Maven, Gradle, wrappers,
 * plugins, convention plugins ni código del repositorio.</p>
 */
public final class DefaultJavaToolchainRequirementResolver implements JavaToolchainRequirementResolver {
    private static final int MAX_ANCESTORS = 12;
    private static final int MAX_MAVEN_PARENTS = 16;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]+)}");
    private static final Pattern GRADLE_LANGUAGE = Pattern.compile(
            "(?s)(?:languageVersion\\s*(?:=|\\.set\\s*\\()\\s*)?JavaLanguageVersion\\.of\\s*\\(\\s*(\\d{1,3})\\s*\\)\\s*\\)?");
    private static final Pattern GRADLE_JVM_TOOLCHAIN = Pattern.compile("(?s)jvmToolchain\\s*\\(\\s*(\\d{1,3})\\s*\\)");
    private static final Pattern GRADLE_VENDOR_CONSTANT = Pattern.compile(
            "(?s)vendor\\s*(?:=|\\.set\\s*\\()\\s*JvmVendorSpec\\.([A-Z][A-Z0-9_]*)\\s*\\)?");
    private static final Pattern GRADLE_VENDOR_TEXT = Pattern.compile(
            "(?s)vendor\\s*(?:=|\\.set\\s*\\()\\s*JvmVendorSpec\\.(?:matching|of)\\s*\\(\\s*['\"]([^'\"]+)['\"]\\s*\\)\\s*\\)?");
    private static final Pattern GRADLE_IMPLEMENTATION = Pattern.compile(
            "(?s)implementation\\s*(?:=|\\.set\\s*\\()\\s*JvmImplementation\\.([A-Z][A-Z0-9_]*)\\s*\\)?");

    @Override
    public JavaToolchainRequirementResolution resolve(SourceRoot sourceRoot) {
        if (sourceRoot == null || sourceRoot.path() == null) {
            return JavaToolchainRequirementResolution.none();
        }
        List<String> warnings = new ArrayList<>();
        Optional<DescriptorDirectory> descriptorDirectory = nearestDescriptorDirectory(sourceRoot.path());
        if (descriptorDirectory.isEmpty()) {
            return JavaToolchainRequirementResolution.none();
        }

        DescriptorDirectory descriptors = descriptorDirectory.get();
        JavaToolchainRequirement maven = descriptors.pom() == null
                ? null : parseMaven(descriptors.pom(), warnings).orElse(null);
        JavaToolchainRequirement gradle = descriptors.gradleFiles().isEmpty()
                ? null : parseGradle(descriptors.gradleFiles(), warnings).orElse(null);

        if (maven != null && gradle != null) {
            if (sameConstraints(maven, gradle)) {
                List<String> evidence = new ArrayList<>(maven.evidence());
                evidence.addAll(gradle.evidence());
                evidence.add("Maven y Gradle expresan restricciones equivalentes; se conserva una única selección.");
                return new JavaToolchainRequirementResolution(new JavaToolchainRequirement(
                        maven.versionConstraint(), maven.vendorConstraint(), maven.implementationConstraint(),
                        maven.runtimeNameConstraint(), maven.runtimeVersionConstraint(),
                        maven.environmentConstraint(), maven.exactTokens(), maven.selectionComparators(),
                        maven.currentRuntimeMode(), maven.origin(), evidence), warnings);
            }
            warnings.add("Se detectaron requirements de toolchain Java distintos en Maven y Gradle dentro de "
                    + descriptors.directory() + "; DMS no elige uno arbitrariamente.");
            return new JavaToolchainRequirementResolution(null, warnings);
        }
        return new JavaToolchainRequirementResolution(maven != null ? maven : gradle, warnings);
    }

    private static Optional<DescriptorDirectory> nearestDescriptorDirectory(Path rawStart) {
        Path cursor = rawStart.toAbsolutePath().normalize();
        if (Files.isRegularFile(cursor)) cursor = cursor.getParent();
        for (int i = 0; cursor != null && i < MAX_ANCESTORS; i++, cursor = cursor.getParent()) {
            Path pom = cursor.resolve("pom.xml");
            List<Path> gradle = new ArrayList<>();
            Path groovy = cursor.resolve("build.gradle");
            Path kotlin = cursor.resolve("build.gradle.kts");
            if (Files.isRegularFile(groovy)) gradle.add(groovy);
            if (Files.isRegularFile(kotlin)) gradle.add(kotlin);
            if (Files.isRegularFile(pom) || !gradle.isEmpty()) {
                return Optional.of(new DescriptorDirectory(cursor,
                        Files.isRegularFile(pom) ? pom : null, List.copyOf(gradle)));
            }
        }
        return Optional.empty();
    }

    private static Optional<JavaToolchainRequirement> parseMaven(Path pom, List<String> warnings) {
        try {
            List<MavenDescriptor> chain = loadMavenChain(pom, warnings);
            if (chain.isEmpty()) return Optional.empty();
            Map<String, String> properties = new LinkedHashMap<>();
            for (MavenDescriptor descriptor : chain) {
                properties.putAll(readProperties(descriptor.project()));
            }
            Map<String, String> resolvedProperties = resolveProperties(properties);

            // El POM más cercano gana sobre el parent local; dentro del POM una ejecución explícita
            // gana sobre la configuración general del plugin.
            List<MavenDescriptor> nearestFirst = new ArrayList<>(chain);
            Collections.reverse(nearestFirst);
            for (MavenDescriptor descriptor : nearestFirst) {
                Optional<JavaToolchainRequirement> requirement = requirementFromMavenPlugin(
                        descriptor, resolvedProperties, warnings);
                if (requirement.isPresent()) return requirement;
            }

            // Las propiedades oficiales del goal select-jdk-toolchain actúan como fallback declarativo
            // cuando no existe una configuración de plugin más específica.
            JavaToolchainRequirement fromProperties = requirementFromMavenProperties(
                    resolvedProperties, chain.getLast().path());
            if (fromProperties != null) return Optional.of(fromProperties);
        } catch (Exception exception) {
            warnings.add("No se pudo interpretar el requirement Maven de " + pom + ": " + safeMessage(exception));
        }
        return Optional.empty();
    }

    private static List<MavenDescriptor> loadMavenChain(Path pom, List<String> warnings) {
        List<MavenDescriptor> childFirst = new ArrayList<>();
        Set<Path> visited = new LinkedHashSet<>();
        Path cursor = pom.toAbsolutePath().normalize();
        for (int i = 0; i < MAX_MAVEN_PARENTS && cursor != null && Files.isRegularFile(cursor); i++) {
            if (!visited.add(cursor)) {
                warnings.add("Ciclo de parent Maven al resolver toolchains: " + cursor);
                break;
            }
            try {
                Document document = parseXml(Files.readString(cursor, StandardCharsets.UTF_8));
                Element project = document.getDocumentElement();
                childFirst.add(new MavenDescriptor(cursor, project));
                Element parent = directChild(project, "parent");
                cursor = localParentPom(cursor, parent);
            } catch (Exception exception) {
                warnings.add("POM ilegible durante resolución de toolchain: " + cursor + " ("
                        + safeMessage(exception) + ")");
                break;
            }
        }
        Collections.reverse(childFirst);
        return List.copyOf(childFirst);
    }

    private static Path localParentPom(Path pom, Element parent) {
        if (parent == null) return null;
        Element relativePath = directChild(parent, "relativePath");
        String raw = relativePath == null ? "../pom.xml" : text(relativePath);
        if (relativePath != null && raw.isBlank()) return null;
        Path candidate = pom.getParent().resolve(raw).normalize();
        return Files.isDirectory(candidate) ? candidate.resolve("pom.xml").normalize() : candidate;
    }

    private static JavaToolchainRequirement requirementFromMavenProperties(
            Map<String, String> properties, Path pom) {
        String version = properties.getOrDefault("toolchain.jdk.version", "");
        String vendor = properties.getOrDefault("toolchain.jdk.vendor", "");
        String env = properties.getOrDefault("toolchain.jdk.env", "");
        String runtimeName = properties.getOrDefault("toolchain.jdk.runtime.name", "");
        String runtimeVersion = properties.getOrDefault("toolchain.jdk.runtime.version", "");
        if (List.of(version, vendor, env, runtimeName, runtimeVersion).stream().allMatch(String::isBlank)) {
            return null;
        }
        String comparator = properties.getOrDefault("toolchain.jdk.comparator", "");
        String mode = properties.getOrDefault("toolchain.jdk.mode", "IfMatch");
        return new JavaToolchainRequirement(version, vendor, "", runtimeName, runtimeVersion, env,
                Map.of(), mavenComparators(comparator), normalizeMavenMode(mode),
                JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN,
                List.of(pom + "#properties toolchain.jdk.*"));
    }

    private static Optional<JavaToolchainRequirement> requirementFromMavenPlugin(
            MavenDescriptor descriptor, Map<String, String> properties, List<String> warnings) {
        // Solo build/plugins activo. No se promueven pluginManagement ni perfiles no evaluados a requirements reales.
        Element build = directChild(descriptor.project(), "build");
        Element plugins = directChild(build, "plugins");
        for (Element plugin : directChildren(plugins, "plugin")) {
            if (!"maven-toolchains-plugin".equals(text(directChild(plugin, "artifactId")))) continue;

            Element executions = directChild(plugin, "executions");
            for (Element execution : directChildren(executions, "execution")) {
                List<String> goals = directChildTexts(directChild(execution, "goals"), "goal");
                Element configuration = directChild(execution, "configuration");
                if (goals.contains("select-jdk-toolchain")) {
                    JavaToolchainRequirement requirement = parseMavenSelectConfiguration(
                            configuration, properties, descriptor.path());
                    if (requirement != null) return Optional.of(requirement);
                }
                if (goals.contains("toolchain")) {
                    JavaToolchainRequirement requirement = parseMavenStandardConfiguration(
                            configuration, properties, descriptor.path(), warnings);
                    if (requirement != null) return Optional.of(requirement);
                }
            }

            Element configuration = directChild(plugin, "configuration");
            JavaToolchainRequirement standard = parseMavenStandardConfiguration(
                    configuration, properties, descriptor.path(), warnings);
            if (standard != null) return Optional.of(standard);
            JavaToolchainRequirement select = parseMavenSelectConfiguration(
                    configuration, properties, descriptor.path());
            if (select != null) return Optional.of(select);
        }
        return Optional.empty();
    }

    private static JavaToolchainRequirement parseMavenSelectConfiguration(
            Element configuration, Map<String, String> properties, Path pom) {
        if (configuration == null) return null;
        String version = firstNonBlank(resolvedChildText(configuration, "version", properties),
                properties.getOrDefault("toolchain.jdk.version", ""));
        String vendor = firstNonBlank(resolvedChildText(configuration, "vendor", properties),
                properties.getOrDefault("toolchain.jdk.vendor", ""));
        String env = firstNonBlank(resolvedChildText(configuration, "env", properties),
                properties.getOrDefault("toolchain.jdk.env", ""));
        String runtimeName = firstNonBlank(resolvedChildText(configuration, "runtimeName", properties),
                properties.getOrDefault("toolchain.jdk.runtime.name", ""));
        String runtimeVersion = firstNonBlank(resolvedChildText(configuration, "runtimeVersion", properties),
                properties.getOrDefault("toolchain.jdk.runtime.version", ""));
        if (List.of(version, vendor, env, runtimeName, runtimeVersion).stream().allMatch(String::isBlank)) {
            return null;
        }
        String comparator = firstNonBlank(resolvedChildText(configuration, "comparator", properties),
                properties.getOrDefault("toolchain.jdk.comparator", ""));
        String mode = firstNonBlank(resolvedChildText(configuration, "useJdk", properties),
                properties.getOrDefault("toolchain.jdk.mode", "IfMatch"));
        return new JavaToolchainRequirement(version, vendor, "", runtimeName, runtimeVersion, env,
                Map.of(), mavenComparators(comparator), normalizeMavenMode(mode),
                JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN,
                List.of(pom + "#maven-toolchains-plugin/select-jdk-toolchain"));
    }

    private static JavaToolchainRequirement parseMavenStandardConfiguration(
            Element configuration, Map<String, String> properties, Path pom, List<String> warnings) {
        if (configuration == null) return null;
        Element toolchains = directChild(configuration, "toolchains");
        Element jdk = toolchains == null ? null : directChild(toolchains, "jdk");
        if (jdk == null) return null;
        Map<String, String> tokens = new LinkedHashMap<>();
        NodeList children = jdk.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (!(children.item(i) instanceof Element child)) continue;
            String key = child.getTagName();
            String value = resolvePlaceholders(text(child), properties);
            if (!key.isBlank() && !value.isBlank()) tokens.put(key.toLowerCase(Locale.ROOT), value);
        }
        if (tokens.isEmpty()) {
            warnings.add("Requirement Maven <jdk> vacío en " + pom + ".");
            return null;
        }
        String version = tokens.remove("version");
        String vendor = tokens.getOrDefault("vendor", "");
        return new JavaToolchainRequirement(version, vendor, "", "", "", "", tokens,
                JavaToolchainRequirementOrigin.MAVEN_STANDARD_TOOLCHAIN,
                List.of(pom + "#maven-toolchains-plugin/toolchain"));
    }

    private static Optional<JavaToolchainRequirement> parseGradle(List<Path> files, List<String> warnings) {
        List<JavaToolchainRequirement> requirements = new ArrayList<>();
        for (Path file : files) {
            try {
                String text = stripGradleComments(Files.readString(file, StandardCharsets.UTF_8));
                String language = firstGroup(GRADLE_LANGUAGE, text);
                if (language.isBlank()) language = firstGroup(GRADLE_JVM_TOOLCHAIN, text);
                String vendor = firstGroup(GRADLE_VENDOR_TEXT, text);
                if (!vendor.isBlank()) {
                    vendor = "contains:" + vendor;
                } else {
                    String constant = firstGroup(GRADLE_VENDOR_CONSTANT, text);
                    vendor = constant.isBlank() ? "" : "known:" + constant;
                }
                String implementation = firstGroup(GRADLE_IMPLEMENTATION, text);
                if (!vendor.isBlank() || !implementation.isBlank()) {
                    if (language.isBlank()) {
                        warnings.add("Gradle declara vendor/implementation sin languageVersion en " + file
                                + "; DMS no aplica una spec inválida.");
                        continue;
                    }
                }
                if (language.isBlank() && vendor.isBlank() && implementation.isBlank()) continue;
                requirements.add(new JavaToolchainRequirement(language, vendor, implementation,
                        "", "", "", Map.of(), JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN,
                        List.of(file + "#java.toolchain")));
            } catch (IOException exception) {
                warnings.add("No se pudo leer configuración Gradle de toolchain: " + file + " ("
                        + safeMessage(exception) + ")");
            }
        }
        if (requirements.isEmpty()) return Optional.empty();
        JavaToolchainRequirement first = requirements.getFirst();
        for (int i = 1; i < requirements.size(); i++) {
            if (!sameConstraints(first, requirements.get(i))) {
                warnings.add("build.gradle y build.gradle.kts expresan requirements distintos; DMS no elige uno al azar.");
                return Optional.empty();
            }
        }
        return Optional.of(first);
    }

    private static List<String> mavenComparators(String raw) {
        String value = raw == null || raw.isBlank() ? "lts,current,env,version,vendor" : raw;
        List<String> result = new ArrayList<>();
        Set<String> allowed = Set.of("lts", "current", "env", "version", "vendor");
        for (String item : value.split(",")) {
            String normalized = item.strip().toLowerCase(Locale.ROOT);
            if (allowed.contains(normalized) && !result.contains(normalized)) {
                result.add(normalized);
            }
        }
        return List.copyOf(result);
    }

    private static String normalizeMavenMode(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (value.equalsIgnoreCase("Never")) return "Never";
        if (value.equalsIgnoreCase("IfSame")) return "IfSame";
        return "IfMatch";
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }

    private static Map<String, String> readProperties(Element project) {
        Map<String, String> result = new LinkedHashMap<>();
        Element properties = directChild(project, "properties");
        if (properties == null) return result;
        NodeList children = properties.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child) {
                result.put(child.getTagName(), text(child));
            }
        }
        return result;
    }

    private static Map<String, String> resolveProperties(Map<String, String> raw) {
        Map<String, String> result = new LinkedHashMap<>(raw == null ? Map.of() : raw);
        for (int pass = 0; pass < 12; pass++) {
            boolean changed = false;
            for (Map.Entry<String, String> entry : new ArrayList<>(result.entrySet())) {
                String resolved = resolvePlaceholders(entry.getValue(), result);
                if (!resolved.equals(entry.getValue())) {
                    result.put(entry.getKey(), resolved);
                    changed = true;
                }
            }
            if (!changed) break;
        }
        return Map.copyOf(result);
    }

    private static String resolvedChildText(Element parent, String name, Map<String, String> properties) {
        return resolvePlaceholders(text(directChild(parent, name)), properties);
    }

    private static String resolvePlaceholders(String value, Map<String, String> properties) {
        String result = value == null ? "" : value.strip();
        for (int pass = 0; pass < 12; pass++) {
            Matcher matcher = PLACEHOLDER.matcher(result);
            StringBuffer buffer = new StringBuffer();
            boolean changed = false;
            while (matcher.find()) {
                String replacement = properties.get(matcher.group(1));
                if (replacement == null) continue;
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
                changed = true;
            }
            if (!changed) return result;
            matcher.appendTail(buffer);
            result = buffer.toString().strip();
        }
        return result;
    }

    private static String firstGroup(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text == null ? "" : text);
        return matcher.find() ? matcher.group(1).strip() : "";
    }

    private static boolean sameConstraints(JavaToolchainRequirement left, JavaToolchainRequirement right) {
        return left.versionConstraint().equalsIgnoreCase(right.versionConstraint())
                && left.vendorConstraint().equalsIgnoreCase(right.vendorConstraint())
                && left.implementationConstraint().equalsIgnoreCase(right.implementationConstraint())
                && left.runtimeNameConstraint().equalsIgnoreCase(right.runtimeNameConstraint())
                && left.runtimeVersionConstraint().equalsIgnoreCase(right.runtimeVersionConstraint())
                && left.environmentConstraint().equalsIgnoreCase(right.environmentConstraint())
                && left.exactTokens().equals(right.exactTokens())
                && left.selectionComparators().equals(right.selectionComparators())
                && left.currentRuntimeMode().equalsIgnoreCase(right.currentRuntimeMode());
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
    }

    private record DescriptorDirectory(Path directory, Path pom, List<Path> gradleFiles) {}
    private record MavenDescriptor(Path path, Element project) {}
}
