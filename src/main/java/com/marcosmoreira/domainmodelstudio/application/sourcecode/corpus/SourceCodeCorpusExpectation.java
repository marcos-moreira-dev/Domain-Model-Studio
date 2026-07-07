package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;

/** Expectativa declarativa y estable; no contiene lógica del parser ni rutas absolutas. */
public record SourceCodeCorpusExpectation(
        SourceCodeCorpusExpectationKind kind,
        String subject,
        String target,
        String qualifier,
        String expectedValue
) {
    public SourceCodeCorpusExpectation {
        if (kind == null) throw new IllegalArgumentException("kind no puede ser nulo.");
        subject = normalize(subject);
        target = normalize(target);
        qualifier = normalize(qualifier);
        expectedValue = normalize(expectedValue);
    }

    public static SourceCodeCorpusExpectation compatibilityVersion(String technologyId, String version) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.COMPATIBILITY_VERSION,
                technologyId, "", "", version);
    }

    public static SourceCodeCorpusExpectation parserBackend(String languageId, String backendId) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.PARSER_BACKEND,
                languageId, "", "", backendId);
    }

    public static SourceCodeCorpusExpectation typePresent(String typeName) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.TYPE_PRESENT,
                typeName, "", "", "");
    }

    public static SourceCodeCorpusExpectation typeKind(String typeName, ParsedCodeTypeKind kind) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.TYPE_KIND,
                typeName, "", "", kind == null ? "UNKNOWN" : kind.name());
    }

    public static SourceCodeCorpusExpectation stereotype(String typeName, String stereotype) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.STEREOTYPE_PRESENT,
                typeName, "", "", stereotype);
    }

    public static SourceCodeCorpusExpectation frameworkFacet(String typeName, String framework, String facetKind) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.FRAMEWORK_FACET_PRESENT,
                typeName, framework, "", facetKind);
    }

    public static SourceCodeCorpusExpectation metadata(String typeName, String key, String value) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.METADATA_EQUALS,
                typeName, "", key, value);
    }

    public static SourceCodeCorpusExpectation relation(String sourceType, String targetType,
                                                       ParsedCodeRelationKind kind) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.RELATION_PRESENT,
                sourceType, targetType, kind == null ? "" : kind.name(), "");
    }

    public static SourceCodeCorpusExpectation relationAny(String sourceType, String targetType) {
        return relation(sourceType, targetType, null);
    }

    public static SourceCodeCorpusExpectation warningAbsent(String fragment) {
        return new SourceCodeCorpusExpectation(SourceCodeCorpusExpectationKind.WARNING_ABSENT,
                fragment, "", "", "");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
