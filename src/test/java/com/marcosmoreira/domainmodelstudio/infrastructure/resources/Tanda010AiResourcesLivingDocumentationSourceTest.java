package com.marcosmoreira.domainmodelstudio.infrastructure.resources;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardarraíl fuente de la Tanda 010: recursos IA deben tener contrato y mapa vivo. */
class Tanda010AiResourcesLivingDocumentationSourceTest {

    @Test
    void exporterShouldGenerateLivingMapAndUseDedicatedBuilder() throws IOException {
        Path exporter = Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/resources/ClasspathAiResourceExporter.java");
        String source = Files.readString(exporter, StandardCharsets.UTF_8);

        assertTrue(source.contains("LIVING_MAP_FILE_NAME"));
        assertTrue(source.contains("01_mapa_vivo_recursos_ia.md"));
        assertTrue(source.contains("AiResourceExportManifestBuilder.buildIndex"));
        assertTrue(source.contains("AiResourceExportManifestBuilder.buildLivingMap"));
    }

    @Test
    void officialResourcesShouldHaveReferenceContractAndAuditService() throws IOException {
        Path contract = Path.of("src/main/resources/ai-resources/00_contrato_recursos_ia.md");
        Path audit = Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/resources/AiResourceLivingDocumentationAuditService.java");
        Path doc = Path.of("docs/tandas/TANDA_010_GRAMATICAS_RECURSOS_IA_DOCUMENTACION_VIVA.md");

        assertTrue(Files.readString(contract, StandardCharsets.UTF_8).contains("no importable como proyecto"));
        assertTrue(Files.readString(audit, StandardCharsets.UTF_8).contains("DefaultDiagramTypeDefinitions"));
        assertTrue(Files.readString(doc, StandardCharsets.UTF_8).contains("01_mapa_vivo_recursos_ia.md"));
    }
}
