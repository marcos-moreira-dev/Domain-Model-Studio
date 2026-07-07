package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda058RepositorySessionSourceContractTest {

    @Test
    void sourceImportKeepsDetailedOutcomeAndHandsEphemeralSessionToShell() throws Exception {
        String importer = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/commands/ImportCommandHandler.java"));
        String coordinator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ProjectSessionCoordinator.java"));

        assertTrue(importer.contains("generateDetailed(request"));
        assertTrue(importer.contains("SourceRepositorySession.open(request, outcome.parseOutcome())"));
        assertTrue(importer.contains("openSourceProjectInNewTab"));
        assertTrue(coordinator.contains("removed.closeSourceRepositorySession()"));
        assertTrue(coordinator.contains("ProjectSession::closeSourceRepositorySession"));
    }
}
