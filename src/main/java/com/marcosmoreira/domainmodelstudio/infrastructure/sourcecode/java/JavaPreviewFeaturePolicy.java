package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import java.util.List;

/** Política efectiva de preview detectada sin ejecutar Maven ni Gradle. */
record JavaPreviewFeaturePolicy(boolean enabled, List<String> evidence) {
    JavaPreviewFeaturePolicy {
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }

    static JavaPreviewFeaturePolicy disabled() {
        return new JavaPreviewFeaturePolicy(false, List.of());
    }
}
