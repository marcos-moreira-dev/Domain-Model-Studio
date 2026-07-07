package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda059ManualRefreshSourceContractTest {

    @Test
    void toolbarAndShellExposeManualRepositoryRefresh() throws Exception {
        String toolbar = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/UmlClassToolbarContributor.java");
        String executor = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/DiagramToolbarActionExecutor.java");
        String shell = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellCommandHandler.java");
        String useCase = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/refresh/RefreshSourceRepositoryFromCodeUseCase.java");

        assertTrue(toolbar.contains("REFRESH_UML_FROM_SOURCE"));
        assertTrue(toolbar.contains("Refrescar código"));
        assertTrue(executor.contains("requestRefreshUmlClassFromSourceCode()"));
        assertTrue(shell.contains("sourceRepositoryRefreshCommand.execute()"));
        assertTrue(useCase.contains("semanticDiffer.compare"));
        assertTrue(useCase.contains("ensureVisualLayout"));
    }

    private String read(String path) throws Exception {
        return Files.readString(Path.of(path), StandardCharsets.UTF_8);
    }
}
