package com.marcosmoreira.domainmodelstudio.presentation.recent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class WelcomeRecentProjectsSourceTest {

    @Test
    void welcomeMustUseClearProjectLanguageAndRealRecentProjects() throws Exception {
        String welcome = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/canvas/WelcomeWorkspaceView.java");
        String store = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/recent/RecentProjectStore.java");
        String open = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ProjectOpenCoordinator.java");
        String save = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ProjectSaveCoordinator.java");

        assertTrue(welcome.contains("Crear proyecto"));
        assertTrue(welcome.contains("elige el tipo de diagrama"));
        assertFalse(welcome.contains("Nuevo modelo conceptual."));
        assertTrue(welcome.contains("viewModel.recentProjects().addListener"));
        assertTrue(welcome.contains("requestOpenRecentProject"));
        assertTrue(store.contains("MAX_ENTRIES = 8"));
        assertTrue(store.contains("Preferences.userRoot()"));
        assertTrue(open.contains("recentProjectStore.record(projectFile)"));
        assertTrue(save.contains("recentProjectStore.record(normalizedTarget)"));
    }

    @Test
    void homeTabMustUseTheProductSpecificDiagramHomeIcon() throws Exception {
        String tab = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/tabs/EditorTabCellView.java");
        String icon = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/tabs/HomeWorkspaceIconView.java");

        assertTrue(tab.contains("HomeWorkspaceIconView.create()"));
        assertFalse(tab.contains("new Label(\"⌂\")"));
        assertTrue(icon.contains("editor-home-icon-node"));
        assertTrue(icon.contains("editor-home-icon-link"));
    }

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }
}
