package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.Optional;

/** Intervalo numérico explícito. No interpreta rangos npm/maven arbitrarios. */
public record CompatibilityVersionRange(
        CompatibilityVersion minimum,
        boolean minimumInclusive,
        CompatibilityVersion maximum,
        boolean maximumInclusive,
        String displayExpression
) {
    public CompatibilityVersionRange {
        displayExpression = normalize(displayExpression);
        if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) {
            throw new IllegalArgumentException("El mínimo del rango no puede superar al máximo.");
        }
    }

    public boolean matches(String rawVersion) {
        Optional<CompatibilityVersion> parsed = CompatibilityVersion.parse(rawVersion);
        return parsed.filter(this::matches).isPresent();
    }

    public boolean matches(CompatibilityVersion version) {
        if (version == null) {
            return false;
        }
        if (minimum != null) {
            int comparison = version.compareTo(minimum);
            if (comparison < 0 || (comparison == 0 && !minimumInclusive)) {
                return false;
            }
        }
        if (maximum != null) {
            int comparison = version.compareTo(maximum);
            if (comparison > 0 || (comparison == 0 && !maximumInclusive)) {
                return false;
            }
        }
        return true;
    }

    public static CompatibilityVersionRange any() {
        return new CompatibilityVersionRange(null, false, null, false, "*");
    }

    public static CompatibilityVersionRange exact(String version) {
        CompatibilityVersion parsed = required(version);
        return new CompatibilityVersionRange(parsed, true, parsed, true, version);
    }

    public static CompatibilityVersionRange closed(String minimum, String maximum) {
        return new CompatibilityVersionRange(required(minimum), true, required(maximum), true,
                ">=" + minimum + " <=" + maximum);
    }

    public static CompatibilityVersionRange closedOpen(String minimum, String maximumExclusive) {
        return new CompatibilityVersionRange(required(minimum), true, required(maximumExclusive), false,
                ">=" + minimum + " <" + maximumExclusive);
    }

    public static CompatibilityVersionRange atLeast(String minimum) {
        return new CompatibilityVersionRange(required(minimum), true, null, false, ">=" + minimum);
    }

    public static CompatibilityVersionRange majorLine(int major) {
        return closedOpen(Integer.toString(major), Integer.toString(major + 1));
    }

    public static CompatibilityVersionRange minorLine(int major, int minor) {
        return closedOpen(major + "." + minor, major + "." + (minor + 1));
    }

    private static CompatibilityVersion required(String value) {
        return CompatibilityVersion.parse(value)
                .orElseThrow(() -> new IllegalArgumentException("Versión no comparable: " + value));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
