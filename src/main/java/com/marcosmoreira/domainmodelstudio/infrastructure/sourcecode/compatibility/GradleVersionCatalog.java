package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lector deliberadamente pequeño de catálogos Gradle TOML.
 *
 * <p>No pretende implementar TOML completo. Solo resuelve las formas oficiales y comunes de
 * {@code [versions]}, {@code [plugins]} y {@code [libraries]} necesarias para convertir aliases
 * realmente usados por el build en evidencia versionada. Ante una forma no entendida, no inventa.</p>
 */
final class GradleVersionCatalog {
    private static final Pattern INLINE_FIELD = Pattern.compile(
            "([A-Za-z0-9_.-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')");

    private final DescriptorText descriptor;
    private final Map<String, String> versions;
    private final Map<String, PluginAlias> plugins;
    private final Map<String, LibraryAlias> libraries;

    private GradleVersionCatalog(
            DescriptorText descriptor,
            Map<String, String> versions,
            Map<String, PluginAlias> plugins,
            Map<String, LibraryAlias> libraries
    ) {
        this.descriptor = descriptor;
        this.versions = Map.copyOf(versions);
        this.plugins = Map.copyOf(plugins);
        this.libraries = Map.copyOf(libraries);
    }

    static Optional<GradleVersionCatalog> read(Path path) throws IOException {
        if (path == null || !java.nio.file.Files.isRegularFile(path)) {
            return Optional.empty();
        }
        DescriptorText descriptor = DescriptorText.read(path);
        Map<String, String> rawVersions = new LinkedHashMap<>();
        Map<String, RawAlias> rawPlugins = new LinkedHashMap<>();
        Map<String, RawAlias> rawLibraries = new LinkedHashMap<>();

        String section = "";
        List<String> logicalLines = logicalLines(descriptor.lines());
        for (String raw : logicalLines) {
            String line = stripComment(raw).strip();
            if (line.isBlank()) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip().toLowerCase(Locale.ROOT);
                continue;
            }
            Assignment assignment = assignment(line);
            if (assignment == null) {
                continue;
            }
            switch (section) {
                case "versions" -> scalar(assignment.value()).ifPresent(value -> rawVersions.put(assignment.key(), value));
                case "plugins" -> rawPlugins.put(assignment.key(), parseRawAlias(assignment.value()));
                case "libraries" -> rawLibraries.put(assignment.key(), parseRawAlias(assignment.value()));
                default -> {
                    // Otras secciones del catálogo no son necesarias para esta fase.
                }
            }
        }

        Map<String, PluginAlias> plugins = new LinkedHashMap<>();
        rawPlugins.forEach((alias, rawAlias) -> {
            String id = firstNonBlank(rawAlias.field("id"), shorthandPart(rawAlias.scalar(), 0, 2));
            String version = resolveVersion(rawAlias, rawVersions, 1, 2);
            if (!id.isBlank()) {
                plugins.put(normalizeAccessor(alias), new PluginAlias(alias, id, version, rawAlias.versionRef()));
            }
        });

        Map<String, LibraryAlias> libraries = new LinkedHashMap<>();
        rawLibraries.forEach((alias, rawAlias) -> {
            String module = rawAlias.field("module");
            if (module.isBlank()) {
                String group = rawAlias.field("group");
                String name = rawAlias.field("name");
                if (!group.isBlank() && !name.isBlank()) {
                    module = group + ":" + name;
                }
            }
            if (module.isBlank()) {
                String group = shorthandPart(rawAlias.scalar(), 0, 3);
                String name = shorthandPart(rawAlias.scalar(), 1, 3);
                if (!group.isBlank() && !name.isBlank()) {
                    module = group + ":" + name;
                }
            }
            String version = resolveVersion(rawAlias, rawVersions, 2, 3);
            if (!module.isBlank()) {
                libraries.put(normalizeAccessor(alias), new LibraryAlias(alias, module, version, rawAlias.versionRef()));
            }
        });

        return Optional.of(new GradleVersionCatalog(descriptor, rawVersions, plugins, libraries));
    }

    DescriptorText descriptor() {
        return descriptor;
    }

    Optional<String> version(String accessor) {
        return Optional.ofNullable(versions.get(findOriginalKey(accessor, versions))).filter(value -> !value.isBlank());
    }

    Optional<PluginAlias> plugin(String accessor) {
        return Optional.ofNullable(plugins.get(normalizeAccessor(accessor)));
    }

    Optional<LibraryAlias> library(String accessor) {
        return Optional.ofNullable(libraries.get(normalizeAccessor(accessor)));
    }

    private static String findOriginalKey(String accessor, Map<String, String> values) {
        String normalized = normalizeAccessor(accessor);
        return values.keySet().stream()
                .filter(key -> normalizeAccessor(key).equals(normalized))
                .findFirst().orElse(accessor);
    }

    static String normalizeAccessor(String alias) {
        return alias == null ? "" : alias.strip().toLowerCase(Locale.ROOT)
                .replace('-', '.')
                .replace('_', '.');
    }

    private static List<String> logicalLines(List<String> physicalLines) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int braces = 0;
        boolean quoted = false;
        char quote = 0;
        for (String physical : physicalLines) {
            if (current.length() > 0) {
                current.append('\n');
            }
            current.append(physical);
            for (int index = 0; index < physical.length(); index++) {
                char character = physical.charAt(index);
                if ((character == '\'' || character == '"') && (index == 0 || physical.charAt(index - 1) != '\\')) {
                    if (!quoted) {
                        quoted = true;
                        quote = character;
                    } else if (quote == character) {
                        quoted = false;
                    }
                    continue;
                }
                if (!quoted) {
                    if (character == '{') braces++;
                    if (character == '}') braces--;
                }
            }
            if (braces <= 0 && !quoted) {
                result.add(current.toString());
                current.setLength(0);
                braces = 0;
            }
        }
        if (current.length() > 0) {
            result.add(current.toString());
        }
        return result;
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        char quote = 0;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if ((character == '\'' || character == '"') && (index == 0 || line.charAt(index - 1) != '\\')) {
                if (!quoted) {
                    quoted = true;
                    quote = character;
                } else if (quote == character) {
                    quoted = false;
                }
            } else if (character == '#' && !quoted) {
                return line.substring(0, index);
            }
        }
        return line;
    }

    private static Assignment assignment(String line) {
        boolean quoted = false;
        char quote = 0;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if ((character == '\'' || character == '"') && (index == 0 || line.charAt(index - 1) != '\\')) {
                if (!quoted) {
                    quoted = true;
                    quote = character;
                } else if (quote == character) {
                    quoted = false;
                }
            } else if (character == '=' && !quoted) {
                String key = line.substring(0, index).strip();
                String value = line.substring(index + 1).strip();
                return key.isBlank() ? null : new Assignment(key, value);
            }
        }
        return null;
    }

    private static RawAlias parseRawAlias(String rawValue) {
        Optional<String> scalar = scalar(rawValue);
        if (scalar.isPresent()) {
            return new RawAlias(scalar.get(), Map.of());
        }
        Map<String, String> fields = new LinkedHashMap<>();
        Matcher matcher = INLINE_FIELD.matcher(rawValue == null ? "" : rawValue);
        while (matcher.find()) {
            fields.put(matcher.group(1), matcher.group(2) != null ? matcher.group(2) : matcher.group(3));
        }
        return new RawAlias("", fields);
    }

    private static Optional<String> scalar(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return Optional.of(value.substring(1, value.length() - 1));
        }
        return Optional.empty();
    }

    private static String resolveVersion(RawAlias rawAlias, Map<String, String> versions, int shorthandIndex, int shorthandSize) {
        String direct = rawAlias.field("version");
        if (!direct.isBlank()) {
            return direct;
        }
        String reference = rawAlias.versionRef();
        if (!reference.isBlank()) {
            return versions.getOrDefault(reference, "");
        }
        return shorthandPart(rawAlias.scalar(), shorthandIndex, shorthandSize);
    }

    private static String shorthandPart(String scalar, int index, int minimumParts) {
        String value = scalar == null ? "" : scalar.strip();
        if (value.isBlank()) {
            return "";
        }
        String[] parts = value.split(":", -1);
        return parts.length >= minimumParts && index < parts.length ? parts[index].strip() : "";
    }

    private static String firstNonBlank(String left, String right) {
        return left != null && !left.isBlank() ? left : right == null ? "" : right;
    }

    record PluginAlias(String alias, String id, String version, String versionRef) {
    }

    record LibraryAlias(String alias, String module, String version, String versionRef) {
        String group() {
            int separator = module.indexOf(':');
            return separator < 0 ? "" : module.substring(0, separator);
        }

        String name() {
            int separator = module.indexOf(':');
            return separator < 0 ? module : module.substring(separator + 1);
        }
    }

    private record Assignment(String key, String value) {
    }

    private record RawAlias(String scalar, Map<String, String> fields) {
        String field(String name) {
            return fields.getOrDefault(name, "");
        }

        String versionRef() {
            return field("version.ref");
        }
    }
}
