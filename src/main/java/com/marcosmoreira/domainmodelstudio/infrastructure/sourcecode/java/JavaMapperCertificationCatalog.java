package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Certificación explícita del mapper neutral por familias sintácticas, sin un corte mágico por release. */
final class JavaMapperCertificationCatalog {
    private static final int MIN_CERTIFIED_RELEASE = 8;
    private static final int MAX_KNOWN_RELEASE = 26;
    private final Map<JavaSyntaxFeature, JavaMapperFeatureCertification> featureSupport;

    JavaMapperCertificationCatalog() {
        EnumMap<JavaSyntaxFeature, JavaMapperFeatureCertification> support =
                new EnumMap<>(JavaSyntaxFeature.class);
        support.put(JavaSyntaxFeature.SWITCH_EXPRESSIONS, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.TEXT_BLOCKS, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.RECORDS, JavaMapperFeatureCertification.CERTIFIED);
        support.put(JavaSyntaxFeature.PATTERN_MATCHING_INSTANCEOF, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.SEALED_TYPES, JavaMapperFeatureCertification.CERTIFIED);
        support.put(JavaSyntaxFeature.RECORD_PATTERNS, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.PATTERN_MATCHING_SWITCH, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.UNNAMED_PATTERNS_AND_VARIABLES, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.STRING_TEMPLATES, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.COMPACT_SOURCE_FILES, JavaMapperFeatureCertification.UNMAPPED);
        support.put(JavaSyntaxFeature.FLEXIBLE_CONSTRUCTOR_BODIES, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        support.put(JavaSyntaxFeature.MODULE_IMPORT_DECLARATIONS, JavaMapperFeatureCertification.PARTIAL);
        support.put(JavaSyntaxFeature.PRIMITIVE_TYPES_IN_PATTERNS, JavaMapperFeatureCertification.TRANSPARENT_TO_NEUTRAL_MODEL);
        this.featureSupport = Map.copyOf(support);
    }

    JavaMapperCertificationAssessment assess(int release, boolean previewEnabled) {
        if (release < MIN_CERTIFIED_RELEASE) {
            return new JavaMapperCertificationAssessment(SourceCodeParserCapabilityLevel.UNSUPPORTED, release,
                    previewEnabled, List.of("El mapper Java de DMS no certifica releases anteriores a Java "
                            + MIN_CERTIFIED_RELEASE + "."));
        }
        if (release > MAX_KNOWN_RELEASE) {
            return new JavaMapperCertificationAssessment(SourceCodeParserCapabilityLevel.UNKNOWN, release,
                    previewEnabled, List.of("La release Java " + release
                            + " es posterior al catálogo sintáctico conocido por esta versión de DMS (Java "
                            + MAX_KNOWN_RELEASE + ")."));
        }

        List<String> findings = new ArrayList<>();
        SourceCodeParserCapabilityLevel level = SourceCodeParserCapabilityLevel.FULL;
        for (JavaSyntaxFeatureGate gate : JavaSyntaxFeatureCatalog.featuresAvailableIn(release, previewEnabled)) {
            JavaMapperFeatureCertification support = featureSupport.getOrDefault(
                    gate.feature(), JavaMapperFeatureCertification.UNMAPPED);
            JavaSyntaxFeatureStage stage = gate.stageIn(release, previewEnabled);
            if (support == JavaMapperFeatureCertification.PARTIAL) {
                level = lower(level, SourceCodeParserCapabilityLevel.PARTIAL);
                findings.add(featureFinding(gate, stage, "certificación parcial"));
            } else if (support == JavaMapperFeatureCertification.UNMAPPED) {
                level = lower(level, SourceCodeParserCapabilityLevel.PARTIAL);
                findings.add(featureFinding(gate, stage, "construct no mapeado de forma neutral"));
            }
        }

        if (previewEnabled) {
            List<JavaSyntaxFeatureGate> previews = JavaSyntaxFeatureCatalog.previewFeaturesIn(release);
            if (previews.isEmpty()) {
                findings.add("El proyecto activa preview, pero Java " + release
                        + " no tiene features sintácticas preview registradas en el catálogo DMS.");
            } else {
                findings.add("Preview habilitado para Java " + release + ": "
                        + previews.stream().map(gate -> gate.feature().displayName()).sorted()
                        .reduce((left, right) -> left + ", " + right).orElse("") + ".");
            }
        }
        if (findings.isEmpty()) {
            findings.add("Mapper neutral certificado para las familias sintácticas relevantes de Java "
                    + release + (previewEnabled ? " con preview" : "") + ".");
        }
        return new JavaMapperCertificationAssessment(level, release, previewEnabled, findings);
    }

    JavaMapperFeatureCertification supportFor(JavaSyntaxFeature feature) {
        return featureSupport.getOrDefault(feature, JavaMapperFeatureCertification.UNMAPPED);
    }

    private static String featureFinding(JavaSyntaxFeatureGate gate,
                                         JavaSyntaxFeatureStage stage,
                                         String status) {
        return "Feature gate " + gate.feature().displayName() + " ("
                + stage.name().toLowerCase(java.util.Locale.ROOT) + "): " + status
                + (gate.reference().isBlank() ? "." : "; referencia " + gate.reference() + ".");
    }

    private static SourceCodeParserCapabilityLevel lower(SourceCodeParserCapabilityLevel left,
                                                         SourceCodeParserCapabilityLevel right) {
        if (left == SourceCodeParserCapabilityLevel.UNSUPPORTED || right == SourceCodeParserCapabilityLevel.UNSUPPORTED) {
            return SourceCodeParserCapabilityLevel.UNSUPPORTED;
        }
        if (left == SourceCodeParserCapabilityLevel.UNKNOWN || right == SourceCodeParserCapabilityLevel.UNKNOWN) {
            return SourceCodeParserCapabilityLevel.UNKNOWN;
        }
        if (left == SourceCodeParserCapabilityLevel.PARTIAL || right == SourceCodeParserCapabilityLevel.PARTIAL) {
            return SourceCodeParserCapabilityLevel.PARTIAL;
        }
        return SourceCodeParserCapabilityLevel.FULL;
    }
}
