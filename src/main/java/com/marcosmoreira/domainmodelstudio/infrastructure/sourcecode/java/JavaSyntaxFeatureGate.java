package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import java.util.List;

/** Gate versionado de una familia sintáctica del lenguaje Java. */
record JavaSyntaxFeatureGate(
        JavaSyntaxFeature feature,
        int finalSinceRelease,
        List<Integer> previewReleases,
        String reference
) {
    JavaSyntaxFeatureGate {
        if (feature == null) {
            throw new IllegalArgumentException("La feature Java no puede ser nula.");
        }
        finalSinceRelease = Math.max(0, finalSinceRelease);
        previewReleases = List.copyOf(previewReleases == null ? List.of() : previewReleases);
        reference = reference == null ? "" : reference.strip();
    }

    boolean availableIn(int release, boolean previewEnabled) {
        return stageIn(release, previewEnabled) != null;
    }

    JavaSyntaxFeatureStage stageIn(int release, boolean previewEnabled) {
        if (finalSinceRelease > 0 && release >= finalSinceRelease) {
            return JavaSyntaxFeatureStage.FINAL;
        }
        if (previewEnabled && previewReleases.contains(release)) {
            return JavaSyntaxFeatureStage.PREVIEW;
        }
        return null;
    }

    boolean isPreviewIn(int release) {
        return previewReleases.contains(release) && !(finalSinceRelease > 0 && release >= finalSinceRelease);
    }
}
