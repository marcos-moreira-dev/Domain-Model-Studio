package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceCodeUmlSemanticDifferTest {

    @Test
    void detectsAddedRemovedAndModifiedSemanticElementsByStableId() {
        UmlClassDiagramDocument before = document(
                List.of(module("m1", "Core")),
                List.of(node("a", "m1", "A"), node("b", "m1", "B")),
                List.of(relation("r1", "a", "b", "usa")));
        UmlClassDiagramDocument after = document(
                List.of(module("m1", "Core actualizado")),
                List.of(node("a", "m1", "A2"), node("c", "m1", "C")),
                List.of(relation("r2", "a", "c", "depende")));

        SourceCodeSemanticDiff diff = new SourceCodeUmlSemanticDiffer().compare(before, after);

        assertEquals(java.util.Set.of("m1"), diff.modifiedModuleIds());
        assertEquals(java.util.Set.of("c"), diff.addedClassIds());
        assertEquals(java.util.Set.of("b"), diff.removedClassIds());
        assertEquals(java.util.Set.of("a"), diff.modifiedClassIds());
        assertEquals(java.util.Set.of("r2"), diff.addedRelationIds());
        assertEquals(java.util.Set.of("r1"), diff.removedRelationIds());
        assertTrue(diff.affectedModuleIds().contains("m1"));
    }

    private UmlClassDiagramDocument document(
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) {
        return new UmlClassDiagramDocument("P", "borrador", LocalDate.of(2026, 7, 5),
                modules, classes, relations, List.of(), "");
    }

    private UmlModuleGroup module(String id, String name) {
        return new UmlModuleGroup(id, name, id, "", "");
    }

    private UmlClassNode node(String id, String moduleId, String name) {
        return new UmlClassNode(id, moduleId, name, "p", UmlClassKind.CLASS, UmlVisibility.PUBLIC,
                "", "", List.of(), "");
    }

    private UmlClassRelation relation(String id, String source, String target, String label) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, label, "", "");
    }
}
