package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias del ciclo de vida de sesiones multiproyecto del shell. */
class ProjectSessionCoordinatorProfessionalTest {

    @Test
    void coordinatorKeepsActiveSessionIndependentFromInsertionOrder() {
        ProjectSessionCoordinator coordinator = new ProjectSessionCoordinator();
        ProjectSession first = coordinator.createProjectSession(project("p1", "Proyecto 1"), false, null);
        ProjectSession second = coordinator.createProjectSession(project("p2", "Proyecto 2"), true, null);

        coordinator.activate(second);

        assertTrue(second == coordinator.activeSession());
        assertEquals(second.tabId, coordinator.activeProjectTabId());
        assertTrue(coordinator.isActive(second));
        assertTrue(!coordinator.isActive(first));
    }

    @Test
    void removeActiveSessionClearsOnlyTheActivePointer() {
        ProjectSessionCoordinator coordinator = new ProjectSessionCoordinator();
        ProjectSession first = coordinator.createProjectSession(project("p1", "Proyecto 1"), false, null);
        ProjectSession second = coordinator.createProjectSession(project("p2", "Proyecto 2"), false, null);
        coordinator.activate(first);

        ProjectSession removed = coordinator.remove(first.tabId);

        assertTrue(first == removed);
        assertTrue(coordinator.activeProjectTabId() == null);
        assertTrue(second == coordinator.get(second.tabId));
    }

    @Test
    void clearProjectSessionsRemovesAllProjectsAndActivePointer() {
        ProjectSessionCoordinator coordinator = new ProjectSessionCoordinator();
        ProjectSession first = coordinator.createProjectSession(project("p1", "Proyecto 1"), false, null);
        coordinator.createProjectSession(project("p2", "Proyecto 2"), true, null);
        coordinator.activate(first);

        coordinator.clearProjectSessions();

        assertTrue(coordinator.sessions().isEmpty());
        assertTrue(coordinator.activeProjectTabId() == null);
        assertTrue(!coordinator.hasActiveProjectTab());
    }

    @Test
    void createMarkdownProjectSessionTracksSourceFileForWriteBack() {
        ProjectSessionCoordinator coordinator = new ProjectSessionCoordinator();
        Path source = Path.of("docs", "optica.md");

        ProjectSession session = coordinator.createMarkdownProjectSession(project("p1", "Proyecto 1"), true, source);

        assertEquals(source, session.sourceMarkdownFile);
    }

    private DiagramProject project(String id, String title) {
        return DiagramProject.blank(id, title);
    }
}
