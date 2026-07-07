package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda035DjangoOrmSourceTest {

    @Test
    void genericWorkerCapturesAssignmentProvenanceWithoutEmbeddingDjangoSemantics() throws Exception {
        String worker = Files.readString(Path.of("src/main/resources/sourcecode/python/dms-python-engine-v1.py"));
        assertTrue(worker.contains("assignment-call-provenance"));
        assertTrue(worker.contains("_assignment_metadata"));
        assertTrue(worker.contains("python.assignmentCall"));
        assertFalse(worker.contains("django.db.models"));
        assertFalse(worker.contains("ForeignKey"));
        assertFalse(worker.contains("exec("));
        assertFalse(worker.contains("eval("));
        assertFalse(worker.contains("importlib"));
        assertFalse(worker.contains("subprocess"));
    }

    @Test
    void djangoSemanticsAreIsolatedAndRequireImportProvenance() throws Exception {
        String enricher = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonDjangoOrmSemanticEnricher.java"));
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonEngineContractSourceCodeParserAdapter.java"));
        String bindings = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonSemanticPluginBindings.java"));
        String catalog = Files.readString(Path.of(
                "src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json"));

        assertTrue(enricher.contains("resolveImportedSymbol"));
        assertTrue(enricher.contains("django.db.models.Model"));
        assertTrue(enricher.contains("frameworkApiExact"));
        assertTrue(adapter.contains("ParsedCodeProjectSemanticPluginPipeline"));
        assertTrue(bindings.contains("PythonDjangoOrmSemanticEnricher"));
        assertTrue(bindings.contains("SemanticPluginIds.DJANGO_ORM"));
        assertTrue(catalog.contains("\"technologyId\": \"django-orm\""));
        assertTrue(catalog.contains("\"id\": \"django-relational-fields\""));
        assertTrue(catalog.contains("\"revision\": \"2026.07."));
    }
}
