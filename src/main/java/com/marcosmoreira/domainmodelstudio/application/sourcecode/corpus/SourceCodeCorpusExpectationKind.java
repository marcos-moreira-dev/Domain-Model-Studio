package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

/** Contratos observables que un caso del corpus puede exigir al pipeline real. */
public enum SourceCodeCorpusExpectationKind {
    COMPATIBILITY_VERSION,
    PARSER_BACKEND,
    TYPE_PRESENT,
    TYPE_KIND,
    STEREOTYPE_PRESENT,
    FRAMEWORK_FACET_PRESENT,
    METADATA_EQUALS,
    RELATION_PRESENT,
    WARNING_ABSENT
}
