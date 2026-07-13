package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Evita reintroducir cálculos globales dentro de consultas y gestos por elemento. */
class GraphLayoutHotPathContractTest {

    @Test
    void elementLookupUsesStoredLayoutBeforeGlobalReconciliation() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/VisualLayoutService.java"));

        assertTrue(source.contains("Optional<NodeLayout> existing = project.layouts().activeLayout().nodeFor(elementId)"));
        assertTrue(source.contains("Optional<ConnectorLayout> existing = project.layouts().activeLayout().connectorById(connectorId)"));
        assertTrue(source.contains("graphLayoutAlreadyComplete(project)"));
    }

    @Test
    void graphViewModelsRememberWhichImmutableDocumentWasLaidOut() throws IOException {
        String logical = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/logicalbusinessgraph/LogicalBusinessGraphViewModel.java"));
        String free = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/freegraph/FreeGraphViewModelCore.java"));
        String modules = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/modulemap/ModuleMapViewModel.java"));
        String behavior = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/BehaviorDiagramViewModel.java"));
        String architecture = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/architecture/ArchitectureDiagramViewModel.java"));

        assertLayoutDocumentIdentityGuard(logical);
        assertLayoutDocumentIdentityGuard(free);
        assertLayoutDocumentIdentityGuard(modules);
        assertLayoutDocumentIdentityGuard(behavior);
        assertLayoutDocumentIdentityGuard(architecture);
    }

    private static void assertLayoutDocumentIdentityGuard(String source) {
        assertTrue(source.contains("layoutDocument"));
        assertTrue(source.contains("layoutDocument == currentDocument"));
    }
}
