package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Candados fuente de la Tanda 009: exportaciones legibles y documentales. */
class Tanda009ExportReadabilitySourceTest {

    @Test
    void svgAndMarkdownUseCasesShouldPassThroughReadabilityPolicies() throws Exception {
        String markdownUseCase = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/export/ExportMarkdownUseCase.java"));
        String svgUseCase = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/export/ExportSvgUseCase.java"));

        assertTrue(markdownUseCase.contains("MarkdownExportReadabilityPolicy"));
        assertTrue(markdownUseCase.contains("readabilityPolicy.normalize"));
        assertTrue(svgUseCase.contains("SvgExportReadabilityPolicy"));
        assertTrue(svgUseCase.contains("readabilityPolicy.normalizeAndValidate"));
    }

    @Test
    void pngExporterShouldUseSharedViewportPolicyInsteadOfAdHocGeometry() throws Exception {
        String pngExporter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/canvas/CanvasPngExporter.java"));

        assertTrue(pngExporter.contains("VisualExportViewportPolicy"));
        assertTrue(pngExporter.contains("viewportPolicy.viewportFor"));
        assertTrue(pngExporter.contains("new Rectangle2D(viewport.minX(), viewport.minY(), viewport.width(), viewport.height())"));
    }

    @Test
    void vectorSvgWritersShouldExposeDocumentaryAccessibilityMetadata() throws Exception {
        String specialized = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/specialized/SpecializedSvgDocumentWriter.java"));
        String chen = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/ChenSvgDiagramExporter.java"));
        String roles = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/rolespermissions/RolesPermissionsMatrixSvgExporter.java"));

        assertTrue(specialized.contains("role=\\\"img\\\""));
        assertTrue(specialized.contains("<title id=\\\"diagram-title\\\">"));
        assertTrue(specialized.contains("<desc id=\\\"diagram-description\\\">"));
        assertTrue(chen.contains("role=\\\"img\\\""));
        assertTrue(roles.contains("generated-by=Domain Model Studio"));
    }
}
