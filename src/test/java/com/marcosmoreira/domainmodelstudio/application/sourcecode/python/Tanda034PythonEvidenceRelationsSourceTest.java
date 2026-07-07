package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda034PythonEvidenceRelationsSourceTest {

    @Test
    void workerBuildsRelationsOnlyFromExplicitAstTypingEvidence() throws Exception {
        String worker = Files.readString(Path.of("src/main/resources/sourcecode/python/dms-python-engine-v1.py"));

        assertTrue(worker.contains("evidence-based-relations"));
        assertTrue(worker.contains("_relation_targets"));
        assertTrue(worker.contains("_field_relations"));
        assertTrue(worker.contains("_signature_relations"));
        assertTrue(worker.contains("constructor-parameter"));
        assertTrue(worker.contains("method-return"));
        assertTrue(worker.contains("type-alias"));
        assertFalse(worker.contains("ServiceSuffix"));
        assertFalse(worker.contains("RepositorySuffix"));
        assertFalse(worker.contains("name_similarity"));
        assertFalse(worker.contains("exec("));
        assertFalse(worker.contains("eval("));
    }

    @Test
    void mapperDelegatesEvidenceHierarchyAndConsumesTypeRefsAndMultiplicities() throws Exception {
        String mapper = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonAstPayloadMapper.java"));
        String support = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonRelationSemanticSupport.java"));

        assertTrue(mapper.contains("PythonRelationSemanticSupport.ensureMetadata"));
        assertTrue(mapper.contains("map.get(\"targetTypeRef\")"));
        assertTrue(mapper.contains("multiplicity(map.get(\"targetMultiplicity\"))"));
        assertTrue(support.contains("SourceCodeRelationInferencePolicy.fieldType"));
        assertTrue(support.contains("SourceCodeRelationInferencePolicy.constructorParameter"));
        assertTrue(support.contains("SourceCodeRelationInferencePolicy.methodSignature"));
        assertTrue(support.contains("SourceCodeSemanticAssertion.unresolved"));
    }

    @Test
    void catalogDeclaresBoundedEvidenceRelationCapability() throws Exception {
        String catalog = Files.readString(Path.of(
                "src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json"));

        assertTrue(catalog.contains("\"revision\": \"2026.07."));
        assertTrue(catalog.contains("\"id\": \"python-evidence-relations\""));
        assertTrue(catalog.contains("Los nombres similares no crean relaciones"));
    }
}
