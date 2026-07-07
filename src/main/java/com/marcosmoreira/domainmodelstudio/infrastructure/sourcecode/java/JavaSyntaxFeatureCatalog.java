package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import java.util.ArrayList;
import java.util.List;

/** Catálogo explícito de evolución sintáctica usado por los feature gates Java. */
final class JavaSyntaxFeatureCatalog {
    private static final List<JavaSyntaxFeatureGate> GATES = List.of(
            gate(JavaSyntaxFeature.SWITCH_EXPRESSIONS, 14, List.of(12, 13), "https://openjdk.org/jeps/361"),
            gate(JavaSyntaxFeature.TEXT_BLOCKS, 15, List.of(13, 14), "https://openjdk.org/jeps/378"),
            gate(JavaSyntaxFeature.RECORDS, 16, List.of(14, 15), "https://openjdk.org/jeps/395"),
            gate(JavaSyntaxFeature.PATTERN_MATCHING_INSTANCEOF, 16, List.of(14, 15), "https://openjdk.org/jeps/394"),
            gate(JavaSyntaxFeature.SEALED_TYPES, 17, List.of(15, 16), "https://openjdk.org/jeps/409"),
            gate(JavaSyntaxFeature.RECORD_PATTERNS, 21, List.of(19, 20), "https://openjdk.org/jeps/440"),
            gate(JavaSyntaxFeature.PATTERN_MATCHING_SWITCH, 21, List.of(17, 18, 19, 20), "https://openjdk.org/jeps/441"),
            gate(JavaSyntaxFeature.UNNAMED_PATTERNS_AND_VARIABLES, 22, List.of(21), "https://openjdk.org/jeps/456"),
            gate(JavaSyntaxFeature.STRING_TEMPLATES, 0, List.of(21, 22), "https://openjdk.org/jeps/459"),
            gate(JavaSyntaxFeature.COMPACT_SOURCE_FILES, 25, List.of(21, 22, 23, 24), "https://openjdk.org/jeps/512"),
            gate(JavaSyntaxFeature.FLEXIBLE_CONSTRUCTOR_BODIES, 25, List.of(22, 23, 24), "https://openjdk.org/jeps/513"),
            gate(JavaSyntaxFeature.MODULE_IMPORT_DECLARATIONS, 25, List.of(23, 24), "https://openjdk.org/jeps/511"),
            gate(JavaSyntaxFeature.PRIMITIVE_TYPES_IN_PATTERNS, 0, List.of(23, 24, 25, 26), "https://openjdk.org/jeps/530")
    );

    private JavaSyntaxFeatureCatalog() {}

    static List<JavaSyntaxFeatureGate> featuresAvailableIn(int release, boolean previewEnabled) {
        List<JavaSyntaxFeatureGate> out = new ArrayList<>();
        for (JavaSyntaxFeatureGate gate : GATES) {
            if (gate.availableIn(release, previewEnabled)) {
                out.add(gate);
            }
        }
        return List.copyOf(out);
    }

    static List<JavaSyntaxFeatureGate> previewFeaturesIn(int release) {
        return GATES.stream().filter(gate -> gate.isPreviewIn(release)).toList();
    }

    static JavaSyntaxFeatureGate gate(JavaSyntaxFeature feature) {
        return GATES.stream().filter(gate -> gate.feature() == feature).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Feature Java sin gate: " + feature));
    }

    private static JavaSyntaxFeatureGate gate(JavaSyntaxFeature feature,
                                              int finalSinceRelease,
                                              List<Integer> previewReleases,
                                              String reference) {
        return new JavaSyntaxFeatureGate(feature, finalSinceRelease, previewReleases, reference);
    }
}
