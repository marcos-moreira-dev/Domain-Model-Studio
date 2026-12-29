package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.theory.ExportTheoryGuidePdfUseCase;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryFigureReference;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryGuidePdfContent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.WritableImage;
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
        List<Path> temporaryImages = new ArrayList<>();
        try {
            Path exported = exporter.export(contentWithFigures(temporaryImages), chosen.toPath());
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
        } finally {
            for (Path temporaryImage : temporaryImages) {
                try {
                    Files.deleteIfExists(temporaryImage);
                } catch (Exception ignored) {
                    // Limpieza de un PNG temporal; no debe alterar el resultado de la exportación.
                }
            }
        }
    }

    static TheoryGuidePdfContent content() {
        return content(false, List.of());
    }

    private static TheoryGuidePdfContent contentWithFigures(List<Path> temporaryImages) {
        return content(true, temporaryImages);
    }

    private static TheoryGuidePdfContent content(boolean withFigures, List<Path> temporaryImages) {
        List<TheoryGuidePdfContent.Category> categories = new ArrayList<>();
        for (ManualCategory category : ManualContent.categories()) {
            List<TheoryGuidePdfContent.Section> sections = new ArrayList<>();
            for (ManualSection section : category.sections()) {
                sections.add(new TheoryGuidePdfContent.Section(section.title(), section.summary(),
                        blocks(section, withFigures, temporaryImages)));
            }
            categories.add(new TheoryGuidePdfContent.Category(category.title(), category.summary(), sections));
        }
        return new TheoryGuidePdfContent("Guía académica — Domain Model Studio", categories);
    }

    private static List<TheoryGuidePdfContent.Block> blocks(
            ManualSection section, boolean withFigures, List<Path> temporaryImages) {
        List<TheoryGuidePdfContent.Block> blocks = new ArrayList<>();
        for (ManualBlock block : section.blocks()) {
            List<TheoryGuidePdfContent.Figure> figures = withFigures
                    ? renderFigures(block.figures(), temporaryImages)
                    : List.of();
            blocks.add(new TheoryGuidePdfContent.Block(block.title(), block.lines(), figures));
        }
        return blocks;
    }

    private static List<TheoryGuidePdfContent.Figure> renderFigures(
            List<TheoryFigureReference> references, List<Path> temporaryImages) {
        List<TheoryGuidePdfContent.Figure> figures = new ArrayList<>();
        for (TheoryFigureReference reference : references) {
            try {
                Node figure = ManualFigureNodeFactory.create(reference);
                Scene scene = new Scene(new Group(figure));
                java.net.URL stylesheet = ManualPdfExportController.class.getResource("/css/app-light.css");
                if (stylesheet != null) {
                    scene.getStylesheets().add(stylesheet.toExternalForm());
                }
                scene.getRoot().applyCss();
                scene.getRoot().layout();
                WritableImage snapshot = figure.snapshot(null, null);
                BufferedImage buffered = SwingFXUtils.fromFXImage(snapshot, null);
                Path temporary = Files.createTempFile("dms-guia-figura-", ".png");
                ImageIO.write(buffered, "png", temporary.toFile());
                temporaryImages.add(temporary);
                figures.add(new TheoryGuidePdfContent.Figure(temporary, reference.caption()));
            } catch (Exception ignored) {
                // Una figura que no se pueda rasterizar no debe impedir la exportación del PDF.
            }
        }
        return figures;
    }
}
