package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardia fuente para impedir volver al descubrimiento limitado a hijos inmediatos. */
class Tanda040RecursiveRootDiscoverySourceTest {
    @Test
    void detectorDelegatesToBoundedRecursiveDiscoveryAndRedundancyPruning() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/FileSystemSourceRootDetector.java"));

        assertTrue(source.contains("RecursiveSourceRootCandidateFinder"));
        assertTrue(source.contains("SourceRootRedundancyPruner"));
        assertFalse(source.contains("Files.list(projectRoot)"));
    }

    @Test
    void candidateFinderPrunesHeavyDirectoriesAndUsesBoundedTraversal() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/RecursiveSourceRootCandidateFinder.java"));

        assertTrue(source.contains("DEFAULT_MAX_DEPTH"));
        assertTrue(source.contains("SourceFileScanPolicy.isIgnoredDirectory"));
        assertTrue(source.contains("Files.walkFileTree"));
    }
}
