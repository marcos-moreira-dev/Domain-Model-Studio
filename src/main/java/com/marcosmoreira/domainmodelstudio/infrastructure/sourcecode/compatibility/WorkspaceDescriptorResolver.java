package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Localiza workspaces npm/pnpm ancestros sin salir de la raíz del proyecto solicitada. */
final class WorkspaceDescriptorResolver {
    private WorkspaceDescriptorResolver() {
    }

    static List<WorkspaceContext> find(
            Path moduleRoot,
            Path projectRoot,
            Consumer<String> warningConsumer
    ) {
        Path module = normalize(moduleRoot);
        Path boundary = normalize(projectRoot);
        if (module == null || boundary == null || !module.startsWith(boundary)) {
            return List.of();
        }

        List<WorkspaceContext> contexts = new ArrayList<>();
        Path current = module.getParent();
        while (current != null && current.startsWith(boundary)) {
            String relative = slash(current.relativize(module));
            Optional<DescriptorText> packageJson = read(current.resolve("package.json"), warningConsumer);
            Optional<DescriptorText> pnpmWorkspace = read(current.resolve("pnpm-workspace.yaml"), warningConsumer);

            boolean npmMember = packageJson.map(descriptor -> isNpmWorkspaceMember(descriptor, relative, warningConsumer)).orElse(false);
            boolean pnpmMember = pnpmWorkspace.map(descriptor -> isPnpmWorkspaceMember(descriptor, relative)).orElse(false);
            if (npmMember || pnpmMember) {
                contexts.add(new WorkspaceContext(current, relative, packageJson.orElse(null), pnpmWorkspace.orElse(null)));
            }
            if (current.equals(boundary)) {
                break;
            }
            current = current.getParent();
        }
        return List.copyOf(contexts);
    }

    private static boolean isNpmWorkspaceMember(
            DescriptorText descriptor,
            String relative,
            Consumer<String> warningConsumer
    ) {
        try {
            Map<String, Object> root = MinimalJsonParser.object(MinimalJsonParser.parse(descriptor.content()));
            Object workspaces = root.get("workspaces");
            List<String> patterns = new ArrayList<>();
            if (workspaces instanceof List<?>) {
                for (Object value : MinimalJsonParser.array(workspaces)) {
                    String pattern = MinimalJsonParser.string(value);
                    if (!pattern.isBlank()) patterns.add(pattern);
                }
            } else {
                Map<String, Object> workspaceObject = MinimalJsonParser.object(workspaces);
                for (Object value : MinimalJsonParser.array(workspaceObject.get("packages"))) {
                    String pattern = MinimalJsonParser.string(value);
                    if (!pattern.isBlank()) patterns.add(pattern);
                }
            }
            return matchesWorkspacePatterns(relative, patterns);
        } catch (RuntimeException exception) {
            warningConsumer.accept("No se pudo interpretar workspaces de " + descriptor.path() + ": " + exception.getMessage());
            return false;
        }
    }

    private static boolean isPnpmWorkspaceMember(DescriptorText descriptor, String relative) {
        List<String> patterns = new ArrayList<>();
        boolean inPackages = false;
        for (String raw : descriptor.lines()) {
            String line = raw.strip();
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            if (!raw.startsWith(" ") && line.endsWith(":")) {
                inPackages = "packages:".equalsIgnoreCase(line);
                continue;
            }
            if (inPackages && line.startsWith("-")) {
                String pattern = unquote(line.substring(1).strip());
                if (!pattern.isBlank()) patterns.add(pattern);
            }
        }
        return matchesWorkspacePatterns(relative, patterns);
    }

    private static boolean matchesWorkspacePatterns(String relative, List<String> patterns) {
        boolean included = false;
        String normalized = slash(Path.of(relative)).replaceAll("^\\./", "");
        for (String rawPattern : patterns) {
            String pattern = rawPattern == null ? "" : rawPattern.strip();
            if (pattern.isBlank()) continue;
            boolean negative = pattern.startsWith("!");
            if (negative) pattern = pattern.substring(1);
            if (globMatches(normalized, pattern)) {
                included = !negative;
            }
        }
        return included;
    }

    private static boolean globMatches(String value, String glob) {
        String normalizedGlob = glob.replace('\\', '/').replaceAll("^\\./", "");
        StringBuilder regex = new StringBuilder("^");
        for (int index = 0; index < normalizedGlob.length(); index++) {
            char character = normalizedGlob.charAt(index);
            if (character == '*') {
                if (index + 1 < normalizedGlob.length() && normalizedGlob.charAt(index + 1) == '*') {
                    regex.append(".*");
                    index++;
                } else {
                    regex.append("[^/]*");
                }
            } else if (character == '?') {
                regex.append("[^/]");
            } else if (".()[]{}+$^|\\".indexOf(character) >= 0) {
                regex.append('\\').append(character);
            } else {
                regex.append(character);
            }
        }
        regex.append("$");
        return Pattern.compile(regex.toString()).matcher(value).matches();
    }

    private static Optional<DescriptorText> read(Path path, Consumer<String> warningConsumer) {
        if (!Files.isRegularFile(path)) return Optional.empty();
        try {
            return Optional.of(DescriptorText.read(path));
        } catch (IOException exception) {
            warningConsumer.accept("No se pudo leer " + path + ": " + exception.getMessage());
            return Optional.empty();
        }
    }

    private static Path normalize(Path path) {
        return path == null ? null : path.toAbsolutePath().normalize();
    }

    private static String slash(Path path) {
        return path == null ? "" : path.toString().replace('\\', '/');
    }

    private static String unquote(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.length() >= 2 && ((normalized.startsWith("\"") && normalized.endsWith("\""))
                || (normalized.startsWith("'") && normalized.endsWith("'")))) {
            return normalized.substring(1, normalized.length() - 1);
        }
        return normalized;
    }

    record WorkspaceContext(
            Path root,
            String relativeModulePath,
            DescriptorText packageJson,
            DescriptorText pnpmWorkspace
    ) {
    }
}
