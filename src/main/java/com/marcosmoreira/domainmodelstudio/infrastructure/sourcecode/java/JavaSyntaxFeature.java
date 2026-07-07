package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

/** Familias sintácticas Java relevantes para la fidelidad del mapper neutral de DMS. */
enum JavaSyntaxFeature {
    SWITCH_EXPRESSIONS("switch expressions"),
    TEXT_BLOCKS("text blocks"),
    RECORDS("records"),
    PATTERN_MATCHING_INSTANCEOF("pattern matching para instanceof"),
    SEALED_TYPES("sealed types"),
    RECORD_PATTERNS("record patterns"),
    PATTERN_MATCHING_SWITCH("pattern matching para switch"),
    UNNAMED_PATTERNS_AND_VARIABLES("unnamed patterns and variables"),
    STRING_TEMPLATES("string templates"),
    COMPACT_SOURCE_FILES("compact source files e instance main methods"),
    FLEXIBLE_CONSTRUCTOR_BODIES("flexible constructor bodies"),
    MODULE_IMPORT_DECLARATIONS("module import declarations"),
    PRIMITIVE_TYPES_IN_PATTERNS("primitive types in patterns, instanceof y switch");

    private final String displayName;

    JavaSyntaxFeature(String displayName) {
        this.displayName = displayName;
    }

    String displayName() {
        return displayName;
    }
}
