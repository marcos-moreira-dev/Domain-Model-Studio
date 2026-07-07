package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda058SourceRepositorySessionLifecycleTest {

    @Test
    void closingTabClosesEphemeralRepositorySession() {
        ProjectSessionCoordinator coordinator = new ProjectSessionCoordinator();
        SourceRepositorySession repositorySession = repositorySession();
        DiagramProject project = DiagramProject.blank("fixture", "Fixture", DiagramTypeId.UML_CLASS);

        ProjectSession tab = coordinator.createSourceProjectSession(project, true, null, repositorySession);
        assertTrue(repositorySession.isOpen());
        assertTrue(tab.sourceRepositorySession().isPresent());

        coordinator.remove(tab.tabId);

        assertFalse(repositorySession.isOpen());
    }

    @Test
    void closingAllTabsReleasesAllRepositorySessions() {
        ProjectSessionCoordinator coordinator = new ProjectSessionCoordinator();
        SourceRepositorySession first = repositorySession();
        SourceRepositorySession second = repositorySession();
        DiagramProject project = DiagramProject.blank("fixture", "Fixture", DiagramTypeId.UML_CLASS);
        coordinator.createSourceProjectSession(project, true, null, first);
        coordinator.createSourceProjectSession(project, true, null, second);

        coordinator.clearProjectSessions();

        assertFalse(first.isOpen());
        assertFalse(second.isOpen());
    }

    private SourceRepositorySession repositorySession() {
        ParsedCodeProject neutral = new ParsedCodeProject(
                "fixture", List.of(), List.of(), List.of(), List.of(), List.of());
        SourceCodeParseOutcome outcome = new SourceCodeParseOutcome(
                neutral, List.of(), List.of(), List.of());
        return SourceRepositorySession.open(
                SourceCodeImportRequest.flexible(Path.of("build", "fixture-repository")), outcome);
    }
}
