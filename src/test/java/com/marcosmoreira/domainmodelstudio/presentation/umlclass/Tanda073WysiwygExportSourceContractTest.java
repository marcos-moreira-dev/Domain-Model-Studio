package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda073WysiwygExportSourceContractTest {

    @Test
    void activeUmlExportMustFreezeProjectionLayoutStylesAndUseSnapshotForPngAndSvg() throws IOException {
        String builder = source("presentation/umlclass/UmlClassVisualExportSnapshotBuilder.java");
        String snapshot = source("application/export/UmlClassVisualExportSnapshot.java");
        String adapter = source("presentation/umlclass/UmlClassSnapshotCanvasAdapter.java");
        String command = source("presentation/shell/commands/ExportCommandHandler.java");
        String svg = source("infrastructure/svg/specialized/UmlClassVisualSnapshotSvgExporter.java");

        assertAll(
                () -> assertTrue(builder.contains("List.copyOf(viewModel.projectedRelations())")),
                () -> assertTrue(builder.contains("073 no recalcula layouts a escondidas")),
                () -> assertTrue(builder.contains("viewModel.currentProject().styleSheet()")),
                () -> assertTrue(snapshot.contains("DiagramStyleSheet styleSheet")),
                () -> assertTrue(snapshot.contains("UmlSourceImportRenderProfile renderProfile")),
                () -> assertTrue(snapshot.contains("UmlClassVisualThresholds visualThresholds")),
                () -> assertTrue(adapter.contains("implements InteractiveCanvasAdapter, CanvasStylePort")),
                () -> assertTrue(command.contains("UmlClassVisualExportDialog.show(provider, ExportFormat.SVG)")),
                () -> assertTrue(command.contains("exportUmlClassVisualSnapshotSvgUseCase()")),
                () -> assertTrue(command.contains("exportPng(umlSnapshot.orElseThrow(), targetFile)")),
                () -> assertTrue(svg.contains("writer.write(model, snapshot.layout())")),
                () -> assertTrue(svg.contains("injectFrozenStyles(svg, snapshot)"))
        );
    }

    private static String source(String relative) throws IOException {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio", relative));
    }
}
