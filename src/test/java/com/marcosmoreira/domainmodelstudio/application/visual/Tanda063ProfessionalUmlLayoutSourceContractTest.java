package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda063ProfessionalUmlLayoutSourceContractTest {

    @Test
    void professionalLayoutKeepsPackageHierarchyAndAdaptiveModulePackingExplicit() throws Exception {
        String subgraph = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassSubgraphPackingPolicy.java"));
        String generator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/DefaultVisualLayoutGenerator.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassModuleLayoutPlanner.java"));

        assertTrue(subgraph.contains("UmlClassPackageComponentPolicy"));
        assertTrue(subgraph.contains("UmlClassProfessionalRelationPolicy"));
        assertTrue(generator.contains("UmlClassModuleLayoutPlanner"));
        assertTrue(planner.contains("TARGET_ASPECT"));
        assertTrue(planner.contains("bestPacking"));
    }
}
