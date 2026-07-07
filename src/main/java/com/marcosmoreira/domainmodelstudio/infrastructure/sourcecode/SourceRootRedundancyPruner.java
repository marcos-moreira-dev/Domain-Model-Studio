package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

/** Elimina roots agregadores que solo envuelven roots más específicos del mismo lenguaje. */
final class SourceRootRedundancyPruner {
    List<SourceRoot> prune(List<SourceRoot> roots, List<String> warnings) {
        List<SourceRoot> result = new ArrayList<>();
        for (SourceRoot root : roots) {
            SourceLanguage language = primaryLanguage(root);
            List<Path> descendants = roots.stream()
                    .filter(candidate -> candidate != root)
                    .filter(candidate -> candidate.supports(language))
                    .map(SourceRoot::path)
                    .map(path -> path.toAbsolutePath().normalize())
                    .filter(path -> path.startsWith(root.path().toAbsolutePath().normalize()))
                    .filter(path -> !path.equals(root.path().toAbsolutePath().normalize()))
                    .toList();
            if (descendants.isEmpty() || hasOwnSourceOutsideDescendants(root.path(), language, descendants, warnings)) {
                result.add(root);
            }
        }
        return List.copyOf(result);
    }

    private static boolean hasOwnSourceOutsideDescendants(
            Path root,
            SourceLanguage language,
            List<Path> descendants,
            List<String> warnings
    ) {
        final boolean[] found = {false};
        Path normalizedRoot = root.toAbsolutePath().normalize();
        try {
            Files.walkFileTree(normalizedRoot, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                    Path normalized = directory.toAbsolutePath().normalize();
                    if (!normalizedRoot.equals(normalized) && SourceFileScanPolicy.isIgnoredDirectory(normalized)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    if (!normalizedRoot.equals(normalized) && descendants.contains(normalized)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return found[0] ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (SourceFileScanPolicy.languageForFileName(file.getFileName().toString()) == language) {
                        found[0] = true;
                        return FileVisitResult.TERMINATE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exception) {
                    warnings.add("No se pudo comprobar redundancia de " + file + ": " + exception.getMessage());
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException exception) {
            warnings.add("No se pudo comprobar si la raíz agregadora " + root + " contiene código propio: "
                    + exception.getMessage());
            return true;
        }
        return found[0];
    }

    private static SourceLanguage primaryLanguage(SourceRoot root) {
        return root.languageVersions().stream()
                .map(version -> version.language())
                .filter(language -> language != SourceLanguage.UNKNOWN)
                .findFirst()
                .orElse(SourceLanguage.UNKNOWN);
    }
}
