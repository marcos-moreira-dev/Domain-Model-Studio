package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda074ProfessionalExportSourceContractTest {

    @Test
    void giantExportShouldStayVectorFirstMultipageAndWysiwygAware() throws Exception {
        String planner = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/export/ProfessionalGiantDiagramExportPlanner.java"));
        String dialog = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/UmlClassVisualExportDialog.java"));
        String roadmap = Files.readString(Path.of(
                "docs/tandas/TANDAS_072_076_ROADMAP_ROUTING_EXPORTACION_VIRTUALIZACION_QA.md"));

        assertAll(
                () -> assertTrue(planner.contains("UmlClassVisualExportSnapshot")),
                () -> assertTrue(planner.contains("VECTOR_FIRST_PIXELS")),
                () -> assertTrue(planner.contains("pageColumns")),
                () -> assertTrue(planner.contains("mosaicColumns")),
                () -> assertTrue(planner.contains("minimumReadableTextPixels")),
                () -> assertTrue(dialog.contains("Plan profesional 074")),
                () -> assertTrue(roadmap.contains("074 aplicada")),
                () -> assertTrue(roadmap.contains("vector-first")),
                () -> assertTrue(roadmap.contains("multipágina"))
        );
    }
}
