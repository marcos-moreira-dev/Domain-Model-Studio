package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class Tanda037PreviewConfidenceSourceTest {

    @Test
    void previewDialogShouldExposeCandidateRelationsConfidenceWarningsAndFilters() throws Exception {
        String dialog = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceCodeImportPreviewDialog.java");
        String relations = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceRelationReviewPane.java");
        String warnings = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourcePreviewWarningsPane.java");

        assertTrue(dialog.contains("Relaciones y confianza"));
        assertTrue(dialog.contains("Warnings"));
        assertTrue(relations.contains("Confirmadas"));
        assertTrue(relations.contains("Candidatas"));
        assertTrue(relations.contains("Solo confianza baja/desconocida"));
        assertTrue(warnings.contains("Acción requerida"));
    }

    @Test
    void previewPipelineShouldReuseRealNeutralParserWithoutChangingUmlDefaultCandidatePolicy() throws Exception {
        String preview = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/PreviewSourceCodeImportUseCase.java");
        String factory = read("src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java");
        String mapper = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/umlclass/SourceCodeToUmlClassDiagramMapper.java");

        assertTrue(preview.contains("previewParser.parseDetailed(request)"));
        assertTrue(preview.contains("SourceCodeRelationReviewFactory"));
        assertTrue(factory.contains("sourceCodeParserUseCase"));
        assertTrue(factory.contains("reviewSemanticTechnologiesUseCase,\n                        sourceCodeParserUseCase"));
        assertTrue(mapper.contains("SourceCodeRelationInferencePolicy.visibleByDefault"));
    }
    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }

}
