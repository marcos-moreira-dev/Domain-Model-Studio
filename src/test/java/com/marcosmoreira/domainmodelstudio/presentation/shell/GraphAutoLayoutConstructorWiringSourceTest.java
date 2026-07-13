package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class GraphAutoLayoutConstructorWiringSourceTest {

    @Test
    void coordinatorIsPassedToFreeGraphCommandsOnly() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellCommandHandler.java"));

        assertTrue(source.contains("this.administrativeWorkspaceCommands = new AdministrativeWorkspaceShellCommands("));
        assertTrue(source.contains("this.freeGraphCommands = new FreeGraphShellCommands("));
        assertTrue(source.contains("this.editorActivationGuard,\n                this.graphAutoLayoutCoordinator);"));
    }
}
