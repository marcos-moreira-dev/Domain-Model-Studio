package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CancellationException;

/** Descubre roots anidados sin recorrer carpetas pesadas ni quedar limitado a hijos inmediatos. */
final class RecursiveSourceRootCandidateFinder {
    static final int DEFAULT_MAX_DEPTH = 12;

    private final int maxDepth;

    RecursiveSourceRootCandidateFinder() {
        this(DEFAULT_MAX_DEPTH);
    }

    RecursiveSourceRootCandidateFinder(int maxDepth) {
        if (maxDepth < 1) {
            throw new IllegalArgumentException("La profundidad máxima de descubrimiento debe ser positiva.");
        }
        this.maxDepth = maxDepth;
    }

    List<Path> find(Path projectRoot, List<String> warnings) {
        List<Path> candidates = new ArrayList<>();
        try {
            Files.walkFileTree(projectRoot, java.util.EnumSet.noneOf(java.nio.file.FileVisitOption.class), maxDepth,
                    new SimpleFileVisitor<>() {
                        @Override
                        public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                            checkInterrupted();
                            if (!projectRoot.equals(directory) && SourceFileScanPolicy.isIgnoredDirectory(directory)) {
                                return FileVisitResult.SKIP_SUBTREE;
                            }
                            if (projectRoot.equals(directory) || SourceProjectMarkerPolicy.hasAnyProjectMarker(directory)) {
                                candidates.add(directory.toAbsolutePath().normalize());
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFileFailed(Path file, IOException exception) {
                            warnings.add("No se pudo inspeccionar " + file + ": " + exception.getMessage());
                            return FileVisitResult.CONTINUE;
                        }
                    });
        } catch (IOException exception) {
            warnings.add("No se pudieron descubrir raíces anidadas bajo " + projectRoot + ": " + exception.getMessage());
        }

        return candidates.stream()
                .distinct()
                .sorted(Comparator
                        .comparingInt((Path path) -> path.getNameCount())
                        .thenComparing(path -> path.toString().replace('\\', '/')))
                .toList();
    }
    private static void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException("Descubrimiento de raíces cancelado.");
        }
    }

}
