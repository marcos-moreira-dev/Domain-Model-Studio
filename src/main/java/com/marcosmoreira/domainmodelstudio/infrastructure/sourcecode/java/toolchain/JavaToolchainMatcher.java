package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Matching conservador de requirements Maven/Gradle contra JDKs realmente descubiertos. */
public final class JavaToolchainMatcher {
    private static final Pattern RANGE = Pattern.compile("([\\[(])\\s*([^,]*)\\s*,\\s*([^\\])}]*)\\s*([\\])])");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    public JavaToolchainMatch match(JavaToolchain toolchain, JavaToolchainRequirement requirement) {
        if (toolchain == null) {
            return new JavaToolchainMatch(false, List.of("No existe una toolchain candidata que contrastar."));
        }
        if (requirement == null || !requirement.constrained()) {
            return JavaToolchainMatch.unconstrained();
        }

        List<String> findings = new ArrayList<>();
        boolean matches = true;

        if (!requirement.versionConstraint().isBlank()) {
            boolean versionMatches = versionMatches(toolchain, requirement);
            findings.add(versionMatches
                    ? "Versión del JDK compatible con '" + requirement.versionConstraint() + "'."
                    : "Versión del JDK incompatible con '" + requirement.versionConstraint() + "'.");
            matches &= versionMatches;
        }

        if (!requirement.vendorConstraint().isBlank()
                && !(requirement.origin() == JavaToolchainRequirementOrigin.MAVEN_STANDARD_TOOLCHAIN
                && requirement.exactTokens().containsKey("vendor"))) {
            boolean vendorMatches = vendorMatches(toolchain, requirement);
            findings.add(vendorMatches
                    ? "Vendor compatible con '" + printableVendor(requirement.vendorConstraint()) + "'."
                    : "Vendor incompatible: JDK='" + toolchain.vendor() + "', requerido='"
                            + printableVendor(requirement.vendorConstraint()) + "'.");
            matches &= vendorMatches;
        }

        if (!requirement.implementationConstraint().isBlank()) {
            boolean implementationMatches = implementationMatches(toolchain, requirement.implementationConstraint());
            findings.add(implementationMatches
                    ? "Implementación JVM compatible con '" + requirement.implementationConstraint() + "'."
                    : "Implementación JVM incompatible: JDK='" + toolchain.implementation() + "', requerida='"
                            + requirement.implementationConstraint() + "'.");
            matches &= implementationMatches;
        }

        matches &= observedExactOptionalToken(toolchain, "runtime.name", requirement.runtimeNameConstraint(), findings);
        // Maven select-jdk-toolchain trata runtimeVersion como token exacto, no como rango.
        matches &= observedExactOptionalToken(toolchain, "runtime.version", requirement.runtimeVersionConstraint(), findings);
        matches &= environmentMatches(toolchain, requirement.environmentConstraint(), findings);

        for (Map.Entry<String, String> token : requirement.exactTokens().entrySet()) {
            boolean tokenMatches = toolchain.selectionToken(token.getKey())
                    .map(actual -> actual.equals(token.getValue()))
                    .orElse(false);
            findings.add(tokenMatches
                    ? "Token Maven " + token.getKey() + " coincide exactamente."
                    : "Token Maven " + token.getKey() + " no coincide exactamente con '" + token.getValue() + "'.");
            matches &= tokenMatches;
        }

        return new JavaToolchainMatch(matches, findings);
    }

    private static boolean versionMatches(JavaToolchain toolchain, JavaToolchainRequirement requirement) {
        String constraint = requirement.versionConstraint();
        if (requirement.origin() == JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN) {
            Integer feature = firstInteger(constraint);
            return feature != null && toolchain.featureVersion() == feature;
        }
        String actual = requirement.origin() == JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN
                ? toolchain.observedToken("version").orElse(Integer.toString(toolchain.featureVersion()))
                : toolchain.selectionToken("version").orElse(Integer.toString(toolchain.featureVersion()));
        return matchesVersionConstraint(actual, constraint, toolchain.featureVersion());
    }

    static boolean matchesVersionConstraint(String actual, String constraint, int featureFallback) {
        String normalizedConstraint = normalize(constraint);
        if (normalizedConstraint.isBlank()) return true;

        List<Version> actualVersions = new ArrayList<>();
        Version parsedActual = Version.parse(actual);
        if (parsedActual != null) actualVersions.add(parsedActual);
        Version feature = Version.parse(Integer.toString(featureFallback));
        if (feature != null && actualVersions.stream().noneMatch(feature::equals)) actualVersions.add(feature);
        if (actualVersions.isEmpty()) return false;

        Matcher ranges = RANGE.matcher(normalizedConstraint);
        boolean foundRange = false;
        while (ranges.find()) {
            foundRange = true;
            String lower = ranges.group(2).strip();
            String upper = ranges.group(3).strip();
            boolean includeLower = "[".equals(ranges.group(1));
            boolean includeUpper = "]".equals(ranges.group(4));
            for (Version actualVersion : actualVersions) {
                if (within(actualVersion, lower, upper, includeLower, includeUpper)) return true;
            }
        }
        if (foundRange) return false;

        Version expected = Version.parse(normalizedConstraint);
        if (expected != null) {
            for (Version actualVersion : actualVersions) {
                if (expected.components().size() == 1) {
                    if (actualVersion.feature() == expected.feature()) return true;
                } else if (actualVersion.compareTo(expected) == 0) {
                    return true;
                }
            }
        }
        return normalize(actual).equals(normalizedConstraint);
    }

    private static boolean within(Version actual, String rawLower, String rawUpper,
                                  boolean includeLower, boolean includeUpper) {
        Version lower = Version.parse(rawLower);
        Version upper = Version.parse(rawUpper);
        if (!rawLower.isBlank() && lower == null) return false;
        if (!rawUpper.isBlank() && upper == null) return false;
        if (lower != null) {
            int cmp = actual.compareTo(lower);
            if (cmp < 0 || (cmp == 0 && !includeLower)) return false;
        }
        if (upper != null) {
            int cmp = actual.compareTo(upper);
            if (cmp > 0 || (cmp == 0 && !includeUpper)) return false;
        }
        return true;
    }

    private static boolean vendorMatches(JavaToolchain toolchain, JavaToolchainRequirement requirement) {
        String requested = requirement.vendorConstraint();
        String actual = toolchain.vendor();
        if (actual.isBlank()) return false;
        if (requirement.origin() != JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN) {
            // select-jdk-toolchain compara metadata real descubierta, no aliases de <provides>.
            return toolchain.observedToken("vendor").map(requested::equals).orElse(false);
        }
        if (requested.startsWith("contains:")) {
            String needle = normalizeIdentity(requested.substring("contains:".length()));
            return !needle.isBlank() && normalizeIdentity(actual).contains(needle);
        }
        String constant = requested.startsWith("known:")
                ? requested.substring("known:".length()) : requested;
        return knownGradleVendorMatches(actual, constant);
    }

    private static boolean knownGradleVendorMatches(String actual, String rawConstant) {
        String value = normalizeIdentity(actual);
        String constant = normalize(rawConstant).toUpperCase(Locale.ROOT);
        List<String> aliases = switch (constant) {
            case "ADOPTIUM" -> List.of("eclipseadoptium", "adoptium", "temurin");
            case "ADOPTOPENJDK" -> List.of("adoptopenjdk");
            case "AMAZON" -> List.of("amazon", "corretto");
            case "APPLE" -> List.of("apple");
            case "AZUL" -> List.of("azul", "zulu");
            case "BELLSOFT" -> List.of("bellsoft", "liberica");
            case "GRAAL_VM" -> List.of("graalvm", "graal");
            case "HEWLETT_PACKARD" -> List.of("hewlettpackard", "hp");
            case "IBM" -> List.of("ibm", "semeru");
            case "JETBRAINS" -> List.of("jetbrains");
            case "MICROSOFT" -> List.of("microsoft");
            case "ORACLE" -> List.of("oracle");
            case "SAP" -> List.of("sap");
            case "TENCENT" -> List.of("tencent");
            default -> List.of(normalizeIdentity(rawConstant));
        };
        return aliases.stream().filter(alias -> !alias.isBlank()).anyMatch(value::contains);
    }

    private static boolean implementationMatches(JavaToolchain toolchain, String requested) {
        String normalized = normalize(requested).toUpperCase(Locale.ROOT);
        if ("VENDOR_SPECIFIC".equals(normalized)) return true;
        String actual = normalizeIdentity(toolchain.implementation());
        return switch (normalized) {
            case "J9" -> actual.contains("openj9") || actual.contains("j9");
            default -> !actual.isBlank() && actual.contains(normalizeIdentity(requested));
        };
    }

    private static boolean exactOptionalToken(JavaToolchain toolchain, String key, String expected,
                                              List<String> findings) {
        if (expected == null || expected.isBlank()) return true;
        Optional<String> actual = toolchain.selectionToken(key);
        boolean result = actual.map(value -> value.equals(expected)).orElse(false);
        findings.add(result
                ? key + " coincide exactamente con '" + expected + "'."
                : key + " no coincide exactamente con '" + expected + "'.");
        return result;
    }

    private static boolean observedExactOptionalToken(JavaToolchain toolchain, String key, String expected,
                                                      List<String> findings) {
        if (expected == null || expected.isBlank()) return true;
        Optional<String> actual = toolchain.observedToken(key);
        boolean result = actual.map(value -> value.equals(expected)).orElse(false);
        findings.add(result
                ? key + " observado coincide exactamente con '" + expected + "'."
                : key + " observado no coincide exactamente con '" + expected + "'.");
        return result;
    }

    private static boolean environmentMatches(JavaToolchain toolchain, String expected,
                                              List<String> findings) {
        if (expected == null || expected.isBlank()) return true;
        String requested = expected.strip();
        boolean observed = toolchain.observedFromEnvironment(requested);
        boolean declaredMembership = toolchain.selectionToken("env")
                .map(value -> List.of(value.split(",")))
                .stream()
                .flatMap(List::stream)
                .map(String::strip)
                .anyMatch(requested::equals);
        boolean result = observed || declaredMembership;
        findings.add(result
                ? "env contiene la variable '" + requested + "'."
                : "env no contiene la variable requerida '" + requested + "'.");
        return result;
    }

    private static Integer firstInteger(String value) {
        Matcher matcher = NUMBER.matcher(normalize(value));
        if (!matcher.find()) return null;
        try {
            return Integer.parseInt(matcher.group());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static String printableVendor(String value) {
        if (value == null) return "";
        int colon = value.indexOf(':');
        return colon >= 0 ? value.substring(colon + 1) : value;
    }

    private static String normalizeIdentity(String value) {
        return normalize(value).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record Version(List<Integer> components) implements Comparable<Version> {
        private Version {
            components = List.copyOf(components);
        }

        static Version parse(String raw) {
            String value = normalize(raw);
            if (value.isBlank()) return null;
            Matcher matcher = Pattern.compile("\\d+").matcher(value);
            List<Integer> values = new ArrayList<>();
            while (matcher.find() && values.size() < 6) {
                try {
                    values.add(Integer.parseInt(matcher.group()));
                } catch (NumberFormatException exception) {
                    return null;
                }
            }
            if (values.isEmpty()) return null;
            if (values.getFirst() == 1 && values.size() > 1) values.removeFirst();
            return new Version(values);
        }

        int feature() {
            return components.getFirst();
        }

        @Override
        public int compareTo(Version other) {
            int size = Math.max(components.size(), other.components.size());
            for (int i = 0; i < size; i++) {
                int left = i < components.size() ? components.get(i) : 0;
                int right = i < other.components.size() ? other.components.get(i) : 0;
                int comparison = Integer.compare(left, right);
                if (comparison != 0) return comparison;
            }
            return 0;
        }
    }
}
