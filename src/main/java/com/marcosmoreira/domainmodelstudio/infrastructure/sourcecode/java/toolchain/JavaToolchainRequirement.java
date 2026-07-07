package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Restricción declarativa de JDK solicitada por Maven o Gradle.
 *
 * <p>No se confunde con la release de sintaxis del proyecto: una build puede pedir un
 * JDK 21 y compilar con {@code --release 17}. La requirement selecciona el JDK; la
 * capability del parser sigue decidiendo qué release imponer al javac real.</p>
 */
public record JavaToolchainRequirement(
        String versionConstraint,
        String vendorConstraint,
        String implementationConstraint,
        String runtimeNameConstraint,
        String runtimeVersionConstraint,
        String environmentConstraint,
        Map<String, String> exactTokens,
        List<String> selectionComparators,
        String currentRuntimeMode,
        JavaToolchainRequirementOrigin origin,
        List<String> evidence
) {
    private static final Set<String> KNOWN_COMPARATORS = Set.of("lts", "current", "env", "version", "vendor");

    public JavaToolchainRequirement {
        versionConstraint = normalize(versionConstraint);
        vendorConstraint = normalize(vendorConstraint);
        implementationConstraint = normalize(implementationConstraint);
        runtimeNameConstraint = normalize(runtimeNameConstraint);
        runtimeVersionConstraint = normalize(runtimeVersionConstraint);
        environmentConstraint = normalize(environmentConstraint);
        currentRuntimeMode = normalize(currentRuntimeMode);
        origin = origin == null ? JavaToolchainRequirementOrigin.UNKNOWN : origin;
        evidence = List.copyOf(evidence == null ? List.of() : evidence.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
        Map<String, String> normalizedTokens = new LinkedHashMap<>();
        if (exactTokens != null) {
            exactTokens.forEach((key, value) -> {
                String normalizedKey = normalize(key).toLowerCase(Locale.ROOT);
                String normalizedValue = normalize(value);
                if (!normalizedKey.isBlank() && !normalizedValue.isBlank()) {
                    normalizedTokens.put(normalizedKey, normalizedValue);
                }
            });
        }
        exactTokens = Map.copyOf(normalizedTokens);
        LinkedHashSet<String> comparators = new LinkedHashSet<>();
        if (selectionComparators != null) {
            selectionComparators.stream()
                    .map(JavaToolchainRequirement::normalize)
                    .map(value -> value.toLowerCase(Locale.ROOT))
                    .filter(KNOWN_COMPARATORS::contains)
                    .forEach(comparators::add);
        }
        selectionComparators = List.copyOf(comparators);
    }

    /** Constructor compatible con los callers de la Tanda 020 y las primeras iteraciones de la 021. */
    public JavaToolchainRequirement(
            String versionConstraint,
            String vendorConstraint,
            String implementationConstraint,
            String runtimeNameConstraint,
            String runtimeVersionConstraint,
            String environmentConstraint,
            Map<String, String> exactTokens,
            JavaToolchainRequirementOrigin origin,
            List<String> evidence
    ) {
        this(versionConstraint, vendorConstraint, implementationConstraint, runtimeNameConstraint,
                runtimeVersionConstraint, environmentConstraint, exactTokens, List.of(), "", origin, evidence);
    }

    public static JavaToolchainRequirement unconstrained() {
        return new JavaToolchainRequirement("", "", "", "", "", "", Map.of(), List.of(), "",
                JavaToolchainRequirementOrigin.UNKNOWN, List.of());
    }

    public boolean constrained() {
        return !versionConstraint.isBlank()
                || !vendorConstraint.isBlank()
                || !implementationConstraint.isBlank()
                || !runtimeNameConstraint.isBlank()
                || !runtimeVersionConstraint.isBlank()
                || !environmentConstraint.isBlank()
                || !exactTokens.isEmpty();
    }

    public boolean mavenSelectPolicy() {
        return origin == JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN;
    }

    public boolean preferCurrentRuntimeWhenMatching() {
        return mavenSelectPolicy() && currentRuntimeMode.equalsIgnoreCase("IfMatch");
    }

    public String summary() {
        List<String> parts = new ArrayList<>();
        addPart(parts, "version", versionConstraint);
        addPart(parts, "vendor", printableVendor(vendorConstraint));
        addPart(parts, "implementation", implementationConstraint);
        addPart(parts, "runtime.name", runtimeNameConstraint);
        addPart(parts, "runtime.version", runtimeVersionConstraint);
        addPart(parts, "env", environmentConstraint);
        exactTokens.forEach((key, value) -> addPart(parts, key, value));
        if (!selectionComparators.isEmpty()) addPart(parts, "comparator", String.join(",", selectionComparators));
        addPart(parts, "useJdk", currentRuntimeMode);
        return parts.isEmpty() ? origin.name() : origin.name() + " [" + String.join(", ", parts) + "]";
    }

    private static void addPart(List<String> parts, String key, String value) {
        if (value != null && !value.isBlank()) {
            parts.add(key + '=' + value);
        }
    }

    private static String printableVendor(String value) {
        String normalized = normalize(value);
        int colon = normalized.indexOf(':');
        return colon >= 0 ? normalized.substring(colon + 1) : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
