package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Une inventario real, perfiles detectados y catálogo semántico sin confundir versiones con comprensión. */
public final class ReviewSemanticTechnologiesUseCase {
    private final SourceTechnologyInventoryPort inventoryPort;
    private final ResolveSemanticTechnologySupportUseCase resolver;

    public ReviewSemanticTechnologiesUseCase(
            SourceTechnologyInventoryPort inventoryPort,
            ResolveSemanticTechnologySupportUseCase resolver
    ) {
        this.inventoryPort = Objects.requireNonNull(inventoryPort, "inventoryPort");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    public SemanticTechnologyReviewResult review(
            SourceCodeImportRequest request,
            SourceScanResult scan,
            List<SourceCompatibilityProfileReview> compatibilityProfiles
    ) {
        SourceTechnologyInventory inventory = inventoryPort.detect(request, scan);
        List<DetectedSourceTechnology> all = new ArrayList<>(inventory.technologies());
        all.addAll(fromCompatibilityProfiles(compatibilityProfiles));

        Map<String, SemanticTechnologyReview> merged = new LinkedHashMap<>();
        for (DetectedSourceTechnology detection : all) {
            SemanticTechnologySupportResolution resolution = resolver.resolve(
                    detection.technologyId(), detection.potentialStructuralImpact());
            String canonicalId = resolution.support().technologyId();
            String key = detection.sourceRootId() + "::" + canonicalId.toLowerCase();
            SemanticTechnologyReview previous = merged.get(key);
            merged.put(key, previous == null
                    ? normalizedReview(detection, resolution)
                    : merge(previous, detection, resolution));
        }

        List<SemanticTechnologyReview> reviews = merged.values().stream()
                .sorted(Comparator.comparing((SemanticTechnologyReview value) -> value.detection().sourceRootId())
                        .thenComparing(value -> value.resolution().support().displayName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new SemanticTechnologyReviewResult(reviews, inventory.warnings());
    }

    private static List<DetectedSourceTechnology> fromCompatibilityProfiles(
            List<SourceCompatibilityProfileReview> profiles
    ) {
        List<DetectedSourceTechnology> detected = new ArrayList<>();
        for (SourceCompatibilityProfileReview review : profiles == null
                ? List.<SourceCompatibilityProfileReview>of()
                : profiles) {
            for (VersionedTechnologySelection selection : review.profile().selections()) {
                String version = selection.effectiveVersion(review.profile().mode())
                        .orElse(selection.detectedVersion());
                detected.add(new DetectedSourceTechnology(
                        selection.technology().id(),
                        selection.technology().displayName(),
                        review.profile().sourceRootId(),
                        selection.technology().language(),
                        version,
                        false,
                        List.of(new SourceTechnologyEvidence(
                                SourceTechnologyEvidenceKind.COMPATIBILITY_PROFILE,
                                review.profile().sourceRootId(),
                                "Tecnología detectada por el perfil versionado."))));
            }
        }
        return detected;
    }

    private static SemanticTechnologyReview normalizedReview(
            DetectedSourceTechnology detection,
            SemanticTechnologySupportResolution resolution
    ) {
        DetectedSourceTechnology normalized = new DetectedSourceTechnology(
                resolution.support().technologyId(),
                resolution.support().displayName(),
                detection.sourceRootId(),
                detection.language(),
                detection.versionHint(),
                detection.potentialStructuralImpact(),
                detection.evidence());
        return new SemanticTechnologyReview(normalized, resolution);
    }

    private static SemanticTechnologyReview merge(
            SemanticTechnologyReview previous,
            DetectedSourceTechnology next,
            SemanticTechnologySupportResolution nextResolution
    ) {
        List<SourceTechnologyEvidence> evidence = new ArrayList<>(previous.detection().evidence());
        for (SourceTechnologyEvidence item : next.evidence()) {
            if (!evidence.contains(item)) {
                evidence.add(item);
            }
        }
        String version = previous.detection().versionHint().isBlank()
                ? next.versionHint()
                : previous.detection().versionHint();
        boolean structural = previous.detection().potentialStructuralImpact() || next.potentialStructuralImpact();
        SemanticTechnologySupportResolution resolution = stronger(previous.resolution(), nextResolution);
        DetectedSourceTechnology merged = new DetectedSourceTechnology(
                resolution.support().technologyId(),
                resolution.support().displayName(),
                previous.detection().sourceRootId(),
                previous.detection().language(),
                version,
                structural,
                evidence);
        return new SemanticTechnologyReview(merged, resolution);
    }

    private static SemanticTechnologySupportResolution stronger(
            SemanticTechnologySupportResolution left,
            SemanticTechnologySupportResolution right
    ) {
        return rank(right.support().supportLevel()) > rank(left.support().supportLevel()) ? right : left;
    }

    private static int rank(SourceCodeSemanticSupportLevel level) {
        return switch (level) {
            case STRUCTURAL_SEMANTICS_SUPPORTED -> 4;
            case UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT -> 3;
            case STRUCTURAL_IMPACT_NOT_EXPECTED -> 2;
            case DETECTED_GENERIC_ONLY -> 1;
        };
    }
}
