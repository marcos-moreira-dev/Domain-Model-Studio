package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda057SourceSizeIndicatorSourceContractTest {

    @Test
    void physicalLineMetricThresholdControlsAndDiscreteBordersStayWiredIntoRealUmlFlow() throws Exception {
        String parser = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/SourceCodeProjectParserUseCase.java");
        String enricher = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/ParsedCodeSourceMetricsEnricher.java");
        String metadata = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/ParsedCodeMetadataKeys.java");
        String mapper = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/umlclass/SourceCodeToUmlClassDiagramMapper.java");
        String toolbar = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/UmlClassToolbarContributor.java");
        String contextual = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/ContextualToolbarView.java");
        String renderKit = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassRenderKit.java");
        String settings = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassSourceSizeIndicatorSettings.java");
        String css = read("src/main/resources/css/uml-class.css");

        assertTrue(parser.contains("ParsedCodeSourceMetricsEnricher"));
        assertTrue(parser.contains("sourceMetricsEnricher.enrich"));
        assertTrue(enricher.contains("countPhysicalLines"));
        assertTrue(metadata.contains("SOURCE_PHYSICAL_LINE_COUNT"));
        assertTrue(mapper.contains("Source physical lines:"));
        assertTrue(toolbar.contains("CONFIGURE_UML_SOURCE_SIZE_INDICATORS"));
        assertTrue(toolbar.contains("DiagramToolbarSection.VIEW"));
        assertTrue(contextual.contains("SpinnerValueFactory.IntegerSpinnerValueFactory"));
        assertTrue(contextual.contains("Aviso"));
        assertTrue(contextual.contains("Crítico"));
        assertTrue(renderKit.contains("uml-class-source-size-warning"));
        assertTrue(renderKit.contains("uml-class-source-size-critical"));
        assertTrue(settings.contains("DEFAULT_WARNING_THRESHOLD = 500"));
        assertTrue(settings.contains("DEFAULT_CRITICAL_THRESHOLD = 800"));
        assertTrue(settings.contains("Preferences"));
        assertTrue(css.contains("#8A5A00"));
        assertTrue(css.contains("#9F1D1D"));
    }

    private String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }
}
