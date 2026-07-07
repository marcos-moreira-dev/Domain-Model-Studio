package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PreviewSourceCodeImportConfidenceTest {

    @Test
    void previewShouldCarryCandidateRelationsConfidenceAndStructuredParserWarnings() {
        Path rootPath = Path.of("demo").toAbsolutePath();
        SourceRoot root = new SourceRoot("main", "Main", rootPath, SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
        SourceFileCandidate file = new SourceFileCandidate(rootPath.resolve("Order.java"), Path.of("Order.java"),
                SourceLanguage.JAVA, root.id());
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(file), List.of(), List.of("scan warning"));
        SourceDirectoryScannerPort scanner = ignored -> scan;

        SourceCodeParserPort parser = new SourceCodeParserPort() {
            @Override
            public boolean supports(SourceLanguage language, SourceLanguageVersion version) {
                return language == SourceLanguage.JAVA;
            }

            @Override
            public ParsedCodeProject parse(SourceCodeParseRequest request) {
                ParsedCodeType order = type("order", "Order", rootPath.resolve("Order.java"));
                ParsedCodeType repository = type("repo", "OrderRepository", rootPath.resolve("OrderRepository.java"));
                Map<String, String> candidateMetadata = SourceCodeRelationInferencePolicy.apply(
                        Map.of(ParsedCodeMetadataKeys.INFERRED, "true"),
                        SourceCodeRelationInferencePolicy.namingConvention("Solo convención nominal."));
                return new ParsedCodeProject("demo", List.of(), List.of(), List.of(order, repository),
                        List.of(new ParsedCodeRelation("candidate", "order", "OrderRepository",
                                ParsedCodeRelationKind.DEPENDENCY, "", candidateMetadata)),
                        List.of("parser warning"));
            }
        };
        SourceCodeProjectParserUseCase parserUseCase = new SourceCodeProjectParserUseCase(
                scanner, new SourceCodeParserRegistry(List.of(parser)), new ParsedCodeProjectNormalizer());
        PreviewSourceCodeImportUseCase previewer = new PreviewSourceCodeImportUseCase(
                scanner, null, null, null, null, parserUseCase);

        SourceCodeImportPreview preview = previewer.preview(SourceCodeImportRequest.flexible(rootPath));

        assertEquals(1, preview.relationReviews().size());
        assertEquals(1, preview.relationReviewCount());
        assertTrue(preview.hasRelationCandidates());
        assertTrue(preview.structuredWarnings().stream()
                .anyMatch(item -> item.category() == SourceCodePreviewWarningCategory.PARSER));
        assertTrue(preview.structuredWarnings().stream()
                .anyMatch(item -> item.category() == SourceCodePreviewWarningCategory.SCAN));
    }

    private static ParsedCodeType type(String id, String name, Path path) {
        return new ParsedCodeType(id, "main", "", name, name, ParsedCodeTypeKind.CLASS,
                path, "", List.of(), List.of(), Map.of());
    }
}
