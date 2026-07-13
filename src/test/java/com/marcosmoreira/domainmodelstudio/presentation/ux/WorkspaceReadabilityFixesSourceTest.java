package com.marcosmoreira.domainmodelstudio.presentation.ux;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class WorkspaceReadabilityFixesSourceTest {
    @Test void checkboxZoomAndLogicalAutoLayoutStayConnected() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/css/workbench.css"));
        String structure = read("behavior/BehaviorStructurePanel.java");
        String command = read("shell/MainShellCommandHandler.java");
        String toolbar = read("toolbar/LogicalBusinessGraphToolbarContributor.java");
        assertTrue(structure.contains("behavior-use-case-neighborhood-filter"));
        assertTrue(css.contains("behavior-use-case-neighborhood-filter:disabled .text"));
        assertTrue(command.contains("logicalBusinessGraphViewModel.reorganizeLayout()"));
        assertTrue(toolbar.contains("reorganizeAction"));
    }
    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/" + relative));
    }
}
