package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadSource;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogRepositoryPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogUpdateResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNoticeSeverity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityRule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityVersionRange;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.LoadSourceCompatibilityCatalogUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

class PreviewSourceCodeImportCompatibilityTest {

    @Test
    void previewShouldExposeProfilesAssessmentsAndOnlyActionableCompatibilityNotices() {
        Path rootPath = Path.of("shop");
        SourceRoot root = new SourceRoot(
                "frontend",
                "Frontend",
                rootPath.resolve("frontend"),
                SourceRootKind.FRONTEND,
                List.of(SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.4.0")));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(
                        root.path().resolve("app.ts"),
                        Path.of("app.ts"),
                        SourceLanguage.TYPESCRIPT,
                        "frontend")),
                List.of(),
                List.of());

        SourceCompatibilityProfile profile = new SourceCompatibilityProfile(
                "frontend-profile",
                "frontend",
                "frontend",
                CompatibilityProfileMode.AUTO,
                List.of(
                        VersionedTechnologySelection.detected(
                                SourceCompatibilityTechnologies.ANGULAR, "21.0.0", ParsedCodeConfidence.HIGH, List.of()),
                        VersionedTechnologySelection.detected(
                                SourceCompatibilityTechnologies.TYPESCRIPT, "5.4.0", ParsedCodeConfidence.HIGH, List.of())));
        var detector = new DetectSourceCompatibilityProfilesUseCase(
                request -> new SourceRootDetectionResult(rootPath, List.of(root), List.of()),
                request -> new SourceCompatibilityDetectionResult(rootPath, List.of(profile), List.of()));

        CompatibilityRule rule = new CompatibilityRule(
                "angular-21-typescript",
                SourceCompatibilityTechnologies.ANGULAR,
                CompatibilityVersionRange.majorLine(21),
                SourceCompatibilityTechnologies.TYPESCRIPT,
                CompatibilityVersionRange.closedOpen("5.9", "6.0"),
                "Angular 21 requiere una línea compatible de TypeScript.",
                "https://example.invalid/angular");
        CompatibilityCatalog catalog = new CompatibilityCatalog(List.of(rule));
        var previewUseCase = new PreviewSourceCodeImportUseCase(
                ignored -> scan,
                detector,
                new LoadSourceCompatibilityCatalogUseCase(repository(catalog)));

        SourceCodeImportPreview preview = previewUseCase.preview(SourceCodeImportRequest.flexible(rootPath));

        assertEquals(1, preview.compatibilityProfiles().size());
        assertTrue(preview.hasIncompatibilities());
        assertTrue(preview.actionableNotices().stream()
                .anyMatch(notice -> notice.severity() == CompatibilityProfileNoticeSeverity.INCOMPATIBLE
                        && notice.action().contains("typescript")));
    }

    private static CompatibilityCatalogRepositoryPort repository(CompatibilityCatalog catalog) {
        return new CompatibilityCatalogRepositoryPort() {
            @Override
            public CompatibilityCatalogLoadResult load() {
                return new CompatibilityCatalogLoadResult(
                        catalog,
                        CompatibilityCatalogLoadSource.ACTIVE_PERSISTED,
                        "",
                        List.of());
            }

            @Override
            public CompatibilityCatalogUpdateResult replace(CompatibilityCatalog candidate, String expectedSha256) {
                throw new UnsupportedOperationException("No se actualiza catálogo en esta prueba.");
            }
        };
    }
}
