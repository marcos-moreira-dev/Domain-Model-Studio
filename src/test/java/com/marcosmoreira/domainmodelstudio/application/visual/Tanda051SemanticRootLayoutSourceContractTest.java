package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda051SemanticRootLayoutSourceContractTest {
    @Test
    void prototypeMustExposeAuditableRootsTraversalAndDepth() throws Exception {
        String prototype = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassSemanticLayoutPrototype.java"));
        String rootPolicy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassSemanticRootPolicy.java"));
        String traversal = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassSemanticTraversalPolicy.java"));
        String ordering = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassNodeOrderingPolicy.java"));

        assertTrue(prototype.contains("UmlClassSemanticLayoutPlan"));
        assertTrue(rootPolicy.contains("explicitEntryPoint"));
        assertTrue(rootPolicy.contains("incoming.getOrDefault(node.id(), 0) == 0"));
        assertTrue(prototype.contains("traversalPolicy.traverse"));
        assertTrue(traversal.contains("breadthFirst"));
        assertTrue(traversal.contains("depthById"));
        // Desde Tanda 053 el orden visual consume el plan jerárquico, que a su vez
        // conserva raíces/recorrido/profundidad y añade SCC + niveles.
        assertTrue(ordering.contains("hierarchicalLayout.plan"));
    }
}
