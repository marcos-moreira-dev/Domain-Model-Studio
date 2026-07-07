package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeUmlGenerationOutcome;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RefreshSourceRepositoryFromCodeUseCaseTest {

    @Test
    void refreshPreservesExistingClassPositionAndAddsLayoutForNewClass() {
        UmlClassDiagramDocument before = document(List.of(node("a", "A")));
        UmlClassDiagramDocument after = document(List.of(node("a", "A actualizada"), node("b", "B")));
        SourceCodeParseOutcome oldOutcome = parseOutcome("antes");
        SourceCodeParseOutcome newOutcome = parseOutcome("despues");
        SourceRepositorySession session = SourceRepositorySession.open(
                SourceCodeImportRequest.flexible(Path.of(".")), oldOutcome);
        VisualLayoutService layouts = new VisualLayoutService();
        DiagramProject current = layouts.ensureVisualLayout(
                DiagramProject.blank("p", "P", DiagramTypeId.UML_CLASS).withUmlClassDiagram(before));
        current = layouts.moveNodeTo(current, VisualElementLayoutIds.umlClass("a"), 777.0, 333.0);

        RefreshSourceRepositoryFromCodeUseCase useCase = new RefreshSourceRepositoryFromCodeUseCase(
                request -> new SourceCodeUmlGenerationOutcome(after, newOutcome),
                new SourceCodeUmlSemanticDiffer(), layouts);
        SourceRepositoryRefreshResult result = useCase.refresh(current, session);

        var activeLayout = result.updatedProject().layouts().activeLayout();
        assertEquals(777.0, activeLayout.nodeFor(VisualElementLayoutIds.umlClass("a")).orElseThrow().x());
        assertEquals(333.0, activeLayout.nodeFor(VisualElementLayoutIds.umlClass("a")).orElseThrow().y());
        assertTrue(activeLayout.nodeFor(VisualElementLayoutIds.umlClass("b")).isPresent());
        assertTrue(result.semanticDiff().modifiedClassIds().contains("a"));
        assertTrue(result.semanticDiff().addedClassIds().contains("b"));
        assertEquals("despues", result.parseOutcome().project().projectName());
        assertEquals("antes", session.neutralProject().projectName());
    }

    private UmlClassDiagramDocument document(List<UmlClassNode> classes) {
        return new UmlClassDiagramDocument("P", "borrador", LocalDate.of(2026, 7, 5),
                List.of(new UmlModuleGroup("m", "M", "m", "", "")), classes, List.of(), List.of(), "");
    }

    private UmlClassNode node(String id, String name) {
        return new UmlClassNode(id, "m", name, "p", UmlClassKind.CLASS, UmlVisibility.PUBLIC,
                "", "", List.of(), "");
    }

    private SourceCodeParseOutcome parseOutcome(String projectName) {
        return new SourceCodeParseOutcome(
                new ParsedCodeProject(projectName, List.of(), List.of(), List.of(), List.of(), List.of()),
                List.of(), List.of(), List.of(), null,
                new SourceScanResult(List.of(), List.of(), List.of(), List.of()));
    }
}
