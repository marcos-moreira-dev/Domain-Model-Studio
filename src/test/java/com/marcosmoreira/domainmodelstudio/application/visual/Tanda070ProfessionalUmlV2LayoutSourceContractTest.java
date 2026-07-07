package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda070ProfessionalUmlV2LayoutSourceContractTest {

    @Test
    void professionalV2LayoutMustUseSemanticRolesAndStrongestUmlBackbone() throws Exception {
        String packing = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassSubgraphPackingPolicy.java"));
        String local = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassProfessionalLocalLayoutPolicy.java"));
        String relation = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassProfessionalRelationPolicy.java"));
        String modules = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassModuleGroupingPolicy.java"));

        assertTrue(packing.contains("UmlClassProfessionalLocalLayoutPolicy"));
        assertTrue(packing.contains("UmlClassSemanticRoleClassifier"));
        assertTrue(local.contains("backboneSelection"));
        assertTrue(local.contains("semanticLayers"));
        assertTrue(relation.contains("UmlClassStructuralRelationTier.HIERARCHY"));
        assertTrue(relation.contains("UmlClassStructuralRelationTier.OWNERSHIP"));
        assertTrue(modules.contains("moduleOrderingRelations"));
    }
}
