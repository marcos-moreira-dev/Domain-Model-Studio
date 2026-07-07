package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Versión numérica comparable; conserva el texto original y evita fingir soporte para rangos npm. */
public final class CompatibilityVersion implements Comparable<CompatibilityVersion> {
    private static final Pattern VERSION = Pattern.compile("(?i)^v?(\\d+(?:\\.\\d+){0,5})$");

    private final String raw;
    private final List<Integer> segments;

    private CompatibilityVersion(String raw, List<Integer> segments) {
        this.raw = raw;
        this.segments = List.copyOf(segments);
    }

    public static Optional<CompatibilityVersion> parse(String raw) {
        String normalized = raw == null ? "" : raw.strip();
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = VERSION.matcher(normalized);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String[] parts = matcher.group(1).split("\\.");
        List<Integer> segments = new ArrayList<>(parts.length);
        try {
            for (String part : parts) {
                segments.add(Integer.parseInt(part));
            }
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
        return Optional.of(new CompatibilityVersion(normalized, segments));
    }

    public String raw() {
        return raw;
    }

    public List<Integer> segments() {
        return segments;
    }

    @Override
    public int compareTo(CompatibilityVersion other) {
        int max = Math.max(segments.size(), other.segments.size());
        for (int index = 0; index < max; index++) {
            int left = index < segments.size() ? segments.get(index) : 0;
            int right = index < other.segments.size() ? other.segments.get(index) : 0;
            int result = Integer.compare(left, right);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    @Override
    public boolean equals(Object candidate) {
        return candidate instanceof CompatibilityVersion other && compareTo(other) == 0;
    }

    @Override
    public int hashCode() {
        int last = segments.size() - 1;
        while (last > 0 && segments.get(last) == 0) {
            last--;
        }
        return segments.subList(0, last + 1).hashCode();
    }

    @Override
    public String toString() {
        return raw;
    }
}
