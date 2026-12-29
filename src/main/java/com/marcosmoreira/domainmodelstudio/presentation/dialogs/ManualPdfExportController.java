package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.theory.ExportTheoryGuidePdfUseCase;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryGuidePdfContent;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/** Guarda la guía académica integrada como PDF desde su propio diálogo. */
final class ManualPdfExportController {

    private ManualPdfExportController() {
    }

    static void export(Stage owner, ExportTheoryGuidePdfUseCase exporter) {
        if (exporter == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exportar guía académica a PDF");
        chooser.setInitialFileName("guia-academica-domain-model-studio.pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        File chosen = chooser.showSaveDialog(owner);
        if (chosen == null) {
            return;
        }
        try {
            Path exported = exporter.export(content(), chosen.toPath());
            Alert confirmation = new Alert(Alert.AlertType.INFORMATION,
                    "PDF exportado en: " + exported.toAbsolutePath(), ButtonType.OK);
            confirmation.initOwner(owner);
            confirmation.setHeaderText("Guía académica exportada");
            confirmation.showAndWait();
        } catch (Exception exception) {
            Alert failure = new Alert(Alert.AlertType.ERROR,
                    "No se pudo exportar la guía: " + exception.getMessage(), ButtonType.OK);
            failure.initOwner(owner);
            failure.setHeaderText("Exportación PDF no completada");
            failure.showAndWait();
        }
    }

    static TheoryGuidePdfContent content() {
        List<TheoryGuidePdfContent.Category> categories = new ArrayList<>();
        for (ManualCategory category : ManualContent.categories()) {
            List<TheoryGuidePdfContent.Section> sections = new ArrayList<>();
            for (ManualSection section : category.sections()) {
                sections.add(new TheoryGuidePdfContent.Section(section.title(), section.summary(), blocks(section)));
            }
            categories.add(new TheoryGuidePdfContent.Category(category.title(), category.summary(), sections));
        }
        return new TheoryGuidePdfContent("Guía académica — Domain Model Studio", categories);
    }

    private static List<TheoryGuidePdfContent.Block> blocks(ManualSection section) {
        List<TheoryGuidePdfContent.Block> blocks = new ArrayList<>();
        for (ManualBlock block : section.blocks()) {
            blocks.add(new TheoryGuidePdfContent.Block(block.title(), block.lines()));
        }
        return blocks;
    }
}
