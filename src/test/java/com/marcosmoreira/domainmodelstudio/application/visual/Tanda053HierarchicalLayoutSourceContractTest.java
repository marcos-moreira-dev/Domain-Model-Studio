package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda053HierarchicalLayoutSourceContractTest {

    @Test
    void hierarchyIsCarriedFromCondensationPlanIntoRealVisualReferences() throws Exception {
        String policy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassHierarchicalLayoutPolicy.java"));
        String layout = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassLayoutPolicy.java"));
        String generator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/DefaultVisualLayoutGenerator.java"));
        String placement = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassHierarchicalPlacementSupport.java"));

        assertTrue(policy.contains("assignLongestPathLevels"));
        assertTrue(policy.contains("minimizeCrossings"));
        assertTrue(policy.contains("crossingCount"));
        assertTrue(layout.contains("hierarchyLevel"));
        assertTrue(layout.contains("hierarchySlot"));
        assertTrue(generator.contains("addHierarchicalClassPositions"));
        assertTrue(generator.contains("UML_HIERARCHY_PLACEMENT.measure"));
        assertTrue(placement.contains("hierarchySlot"));
        assertTrue(placement.contains("addPositions"));
    }
}
