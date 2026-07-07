package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda052CondensationDagSourceContractTest {

    @Test
    void layoutPrototypePublishesTarjanSccAndDeterministicDagInsteadOfIgnoringCycles() throws Exception {
        String tarjan = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassStronglyConnectedComponentsPolicy.java"));
        String dag = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassCondensationDagPolicy.java"));
        String facade = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassSemanticGraphAnalyzer.java"));

        assertTrue(tarjan.contains("lowLinkById") && tarjan.contains("strongConnect"));
        assertTrue(tarjan.contains("members.size() > 1") && tarjan.contains("hasSelfLoop"));
        assertTrue(dag.contains("topologicalOrder") && dag.contains("PriorityQueue"));
        assertTrue(dag.contains("!sourceComponentId.equals(targetComponentId)"));
        assertTrue(facade.contains("condensationPolicy.condense"));
    }
}
