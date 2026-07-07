package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import java.util.Optional;

/** Versión Python comparable sin asumir una release máxima hardcodeada. */
public record PythonVersion(int major, int minor, int patch) implements Comparable<PythonVersion> {
    public PythonVersion {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException("Los componentes de versión no pueden ser negativos.");
        }
    }

    public static Optional<PythonVersion> parse(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) return Optional.empty();
        String[] parts = normalized.split("\\.");
        if (parts.length < 2) return Optional.empty();
        try {
            return Optional.of(new PythonVersion(
                    integerPrefix(parts[0]),
                    integerPrefix(parts[1]),
                    parts.length > 2 ? integerPrefix(parts[2]) : 0));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    @Override
    public int compareTo(PythonVersion other) {
        if (other == null) return 1;
        int majorCompare = Integer.compare(major, other.major);
        if (majorCompare != 0) return majorCompare;
        int minorCompare = Integer.compare(minor, other.minor);
        return minorCompare != 0 ? minorCompare : Integer.compare(patch, other.patch);
    }

    private static int integerPrefix(String raw) {
        int end = 0;
        while (end < raw.length() && Character.isDigit(raw.charAt(end))) end++;
        if (end == 0) throw new NumberFormatException(raw);
        return Integer.parseInt(raw.substring(0, end));
    }
}
