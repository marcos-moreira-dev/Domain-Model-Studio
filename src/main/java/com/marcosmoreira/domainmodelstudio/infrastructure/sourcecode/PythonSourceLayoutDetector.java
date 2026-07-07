package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detecta raíces importables Python declaradas por packaging moderno/legacy.
 *
 * <p>La raíz de proyecto (donde vive {@code pyproject.toml}) no siempre es la raíz
 * de importación. En un layout {@code src/}, por ejemplo, {@code src/acme/x.py}
 * debe producir el módulo {@code acme.x}, no {@code src.acme.x}. Esta política es
 * deliberadamente conservadora: solo devuelve directorios existentes que contienen
 * al menos un archivo {@code .py}.</p>
 */
final class PythonSourceLayoutDetector {
    private static final Pattern TOML_PACKAGE_DIR = Pattern.compile(
            "(?im)^\\s*package-dir\\s*=\\s*\\{\\s*(?:\"\"|'')\\s*=\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern TOML_PACKAGE_FROM = Pattern.compile(
            "(?i)\\bfrom\\s*=\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern TOML_SIMPLE_PACKAGE_DIR = Pattern.compile(
            "(?im)^\\s*package-dir\\s*=\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern SETUP_CFG_PACKAGE_DIR = Pattern.compile(
            "(?ims)^\\s*package_dir\\s*=\\s*(?:\\r?\\n)?\\s*=\\s*([^\\r\\n#;]+)");
    private static final Pattern SETUP_PY_PACKAGE_DIR = Pattern.compile(
            "(?is)package_dir\\s*=\\s*\\{\\s*(?:''|\"\")\\s*:\\s*['\"]([^'\"]+)['\"]");

    List<Path> importRoots(Path projectRoot, List<String> warnings) {
        if (projectRoot == null || !Files.isDirectory(projectRoot)) {
            return List.of();
        }
        Path normalizedRoot = projectRoot.toAbsolutePath().normalize();
        Set<Path> candidates = new LinkedHashSet<>();

        // Convención PyPA/setuptools/Poetry más frecuente. Se acepta también para
        // namespace packages PEP 420: no exigimos __init__.py.
        addIfPythonTree(normalizedRoot, normalizedRoot.resolve("src"), candidates);

        inspectPyproject(normalizedRoot, candidates, warnings);
        inspectSetupCfg(normalizedRoot, candidates, warnings);
        inspectSetupPy(normalizedRoot, candidates, warnings);

        return candidates.stream()
                .map(path -> path.toAbsolutePath().normalize())
                .filter(path -> path.startsWith(normalizedRoot))
                .filter(path -> !path.equals(normalizedRoot))
                .distinct()
                .sorted(java.util.Comparator.comparing(path -> normalizedRoot.relativize(path).toString().replace('\\', '/')))
                .toList();
    }

    private static void inspectPyproject(Path root, Set<Path> candidates, List<String> warnings) {
        Path descriptor = root.resolve("pyproject.toml");
        String text = read(descriptor, warnings);
        if (text.isBlank()) {
            return;
        }
        collectMatches(root, text, TOML_PACKAGE_DIR, candidates);
        collectMatches(root, text, TOML_PACKAGE_FROM, candidates);
        collectMatches(root, text, TOML_SIMPLE_PACKAGE_DIR, candidates);
    }

    private static void inspectSetupCfg(Path root, Set<Path> candidates, List<String> warnings) {
        String text = read(root.resolve("setup.cfg"), warnings);
        if (text.isBlank()) {
            return;
        }
        collectMatches(root, text, SETUP_CFG_PACKAGE_DIR, candidates);
    }

    private static void inspectSetupPy(Path root, Set<Path> candidates, List<String> warnings) {
        String text = read(root.resolve("setup.py"), warnings);
        if (text.isBlank()) {
            return;
        }
        collectMatches(root, text, SETUP_PY_PACKAGE_DIR, candidates);
    }

    private static void collectMatches(Path root, String text, Pattern pattern, Set<Path> candidates) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            addIfPythonTree(root, root.resolve(cleanRelative(matcher.group(1))), candidates);
        }
    }

    private static void addIfPythonTree(Path projectRoot, Path candidate, Set<Path> candidates) {
        if (candidate == null) {
            return;
        }
        Path normalized = candidate.toAbsolutePath().normalize();
        if (!normalized.startsWith(projectRoot) || !Files.isDirectory(normalized) || !containsPythonSource(normalized)) {
            return;
        }
        candidates.add(normalized);
    }

    private static boolean containsPythonSource(Path root) {
        try (var stream = Files.walk(root, 12)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> !isIgnoredUnder(root, path))
                    .anyMatch(path -> path.getFileName() != null
                            && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".py"));
        } catch (IOException exception) {
            return false;
        }
    }

    private static boolean isIgnoredUnder(Path root, Path file) {
        Path current = file.getParent();
        while (current != null && current.startsWith(root) && !current.equals(root)) {
            if (SourceFileScanPolicy.isIgnoredDirectory(current)) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private static String cleanRelative(String raw) {
        String value = raw == null ? "" : raw.strip().replace('\\', '/');
        while (value.startsWith("./")) {
            value = value.substring(2);
        }
        return value;
    }

    private static String read(Path path, List<String> warnings) {
        if (!Files.isRegularFile(path)) {
            return "";
        }
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            if (warnings != null) {
                warnings.add("No se pudo inspeccionar layout Python en " + path + ": " + exception.getMessage());
            }
            return "";
        }
    }
}
