package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** JDK local descubierto y verificado sin asumir que todos los JDK instalados son equivalentes. */
public record JavaToolchain(
        String id,
        Path home,
        Path javaExecutable,
        Path javacExecutable,
        int featureVersion,
        String runtimeVersion,
        JavaToolchainOrigin origin,
        List<String> evidence,
        boolean currentRuntime,
        String vendor,
        String vendorVersion,
        String runtimeName,
        String implementation,
        Map<String, String> providedTokens,
        Map<String, String> observedTokens,
        Set<String> environmentNames
) {
    public JavaToolchain {
        id = normalize(id);
        if (id.isBlank()) {
            throw new IllegalArgumentException("El id de la toolchain Java no puede estar vacío.");
        }
        if (home == null || javaExecutable == null || javacExecutable == null) {
            throw new IllegalArgumentException("Una toolchain Java requiere home, java y javac.");
        }
        home = home.toAbsolutePath().normalize();
        javaExecutable = javaExecutable.toAbsolutePath().normalize();
        javacExecutable = javacExecutable.toAbsolutePath().normalize();
        featureVersion = Math.max(0, featureVersion);
        runtimeVersion = normalize(runtimeVersion);
        origin = origin == null ? JavaToolchainOrigin.UNKNOWN : origin;
        evidence = List.copyOf(evidence == null ? List.of() : evidence.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
        vendor = normalize(vendor);
        vendorVersion = normalize(vendorVersion);
        runtimeName = normalize(runtimeName);
        implementation = normalize(implementation);
        providedTokens = normalizeTokens(providedTokens);
        observedTokens = normalizeTokens(observedTokens);
        LinkedHashSet<String> environments = new LinkedHashSet<>();
        if (environmentNames != null) {
            environmentNames.stream()
                    .filter(value -> value != null && !value.isBlank())
                    .map(String::strip)
                    .forEach(environments::add);
        }
        environmentNames = Set.copyOf(environments);
    }

    /** Constructor compatible con la versión previa de la Tanda 021. */
    public JavaToolchain(
            String id,
            Path home,
            Path javaExecutable,
            Path javacExecutable,
            int featureVersion,
            String runtimeVersion,
            JavaToolchainOrigin origin,
            List<String> evidence,
            boolean currentRuntime,
            String vendor,
            String vendorVersion,
            String runtimeName,
            String implementation,
            Map<String, String> providedTokens,
            Set<String> environmentNames
    ) {
        this(id, home, javaExecutable, javacExecutable, featureVersion, runtimeVersion, origin, evidence,
                currentRuntime, vendor, vendorVersion, runtimeName, implementation,
                providedTokens, Map.of(), environmentNames);
    }

    /** Constructor compatible con la primera versión enriquecida de la Tanda 021. */
    public JavaToolchain(
            String id,
            Path home,
            Path javaExecutable,
            Path javacExecutable,
            int featureVersion,
            String runtimeVersion,
            JavaToolchainOrigin origin,
            List<String> evidence,
            boolean currentRuntime,
            String vendor,
            String vendorVersion,
            String runtimeName,
            String implementation,
            Map<String, String> providedTokens
    ) {
        this(id, home, javaExecutable, javacExecutable, featureVersion, runtimeVersion, origin, evidence,
                currentRuntime, vendor, vendorVersion, runtimeName, implementation,
                providedTokens, Map.of(), Set.of());
    }

    /** Constructor compatible con la Tanda 020. */
    public JavaToolchain(
            String id,
            Path home,
            Path javaExecutable,
            Path javacExecutable,
            int featureVersion,
            String runtimeVersion,
            JavaToolchainOrigin origin,
            List<String> evidence,
            boolean currentRuntime
    ) {
        this(id, home, javaExecutable, javacExecutable, featureVersion, runtimeVersion, origin, evidence,
                currentRuntime, "", "", "", "", Map.of(), Map.of(), Set.of());
    }

    public String displayLabel() {
        String version = runtimeVersion.isBlank() ? Integer.toString(featureVersion) : runtimeVersion;
        String vendorLabel = vendor.isBlank() ? "" : ", " + vendor;
        return "JDK " + version + vendorLabel + " (" + origin + ")";
    }

    /** Valor para matching Maven estándar; los tokens explícitos de toolchains.xml tienen prioridad. */
    public Optional<String> selectionToken(String rawKey) {
        String key = normalize(rawKey).toLowerCase(Locale.ROOT);
        if (key.isBlank()) return Optional.empty();
        String provided = providedTokens.get(key);
        if (provided != null && !provided.isBlank()) return Optional.of(provided);
        return observedToken(key);
    }

    /** Identidad real observada del JDK, sin contaminarla con aliases de {@code <provides>}. */
    public Optional<String> observedToken(String rawKey) {
        String key = normalize(rawKey).toLowerCase(Locale.ROOT);
        if (key.isBlank()) return Optional.empty();
        String observed = observedTokens.get(key);
        if (observed != null && !observed.isBlank()) return Optional.of(observed);
        return switch (key) {
            case "version" -> optional(Integer.toString(featureVersion));
            case "vendor" -> optional(vendor);
            case "vendor.version" -> optional(vendorVersion);
            case "runtime.name" -> optional(runtimeName);
            case "runtime.version" -> optional(runtimeVersion);
            case "current" -> Optional.of(Boolean.toString(currentRuntime));
            case "lts" -> Optional.of(Boolean.toString(isKnownLtsFeature(featureVersion)));
            case "env" -> environmentNames.isEmpty()
                    ? Optional.empty() : Optional.of(String.join(",", environmentNames));
            default -> Optional.empty();
        };
    }

    public boolean observedFromEnvironment(String name) {
        String expected = normalize(name);
        if (expected.isBlank()) return false;
        return environmentNames.stream().anyMatch(expected::equals);
    }

    public boolean lts() {
        String explicit = observedTokens.get("lts");
        if (explicit != null && !explicit.isBlank()) return Boolean.parseBoolean(explicit);
        return isKnownLtsFeature(featureVersion);
    }

    private static Map<String, String> normalizeTokens(Map<String, String> source) {
        Map<String, String> tokens = new LinkedHashMap<>();
        if (source != null) {
            source.forEach((key, value) -> {
                String normalizedKey = normalize(key).toLowerCase(Locale.ROOT);
                String normalizedValue = normalize(value);
                if (!normalizedKey.isBlank() && !normalizedValue.isBlank()) {
                    tokens.put(normalizedKey, normalizedValue);
                }
            });
        }
        return Map.copyOf(tokens);
    }

    private static boolean isKnownLtsFeature(int feature) {
        return feature == 8 || feature == 11 || feature == 17 || feature == 21 || feature == 25;
    }

    private static Optional<String> optional(String value) {
        String normalized = normalize(value);
        return normalized.isBlank() ? Optional.empty() : Optional.of(normalized);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
