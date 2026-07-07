package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import java.util.ArrayList;
import java.util.List;

/** Evalúa expectativas contra el outcome real sin conocer parsers concretos ni frameworks. */
public final class SourceCodeCorpusCaseAuditor {

    public SourceCodeCorpusCaseResult audit(SourceCodeCorpusCase corpusCase, SourceCodeParseOutcome outcome) {
        if (corpusCase == null) throw new IllegalArgumentException("corpusCase no puede ser nulo.");
        if (outcome == null) throw new IllegalArgumentException("outcome no puede ser nulo.");
        List<SourceCodeCorpusExpectationResult> results = new ArrayList<>();
        for (SourceCodeCorpusExpectation expectation : corpusCase.expectations()) {
            results.add(evaluate(expectation, outcome));
        }
        return new SourceCodeCorpusCaseResult(corpusCase.id(), results);
    }

    private SourceCodeCorpusExpectationResult evaluate(SourceCodeCorpusExpectation expectation,
                                                       SourceCodeParseOutcome outcome) {
        return switch (expectation.kind()) {
            case COMPATIBILITY_VERSION -> compatibilityVersion(expectation, outcome);
            case PARSER_BACKEND -> parserBackend(expectation, outcome);
            case TYPE_PRESENT -> typePresent(expectation, outcome);
            case TYPE_KIND -> typeKind(expectation, outcome);
            case STEREOTYPE_PRESENT -> stereotype(expectation, outcome);
            case FRAMEWORK_FACET_PRESENT -> frameworkFacet(expectation, outcome);
            case METADATA_EQUALS -> metadata(expectation, outcome);
            case RELATION_PRESENT -> relation(expectation, outcome);
            case WARNING_ABSENT -> warningAbsent(expectation, outcome);
        };
    }

    private SourceCodeCorpusExpectationResult compatibilityVersion(SourceCodeCorpusExpectation expectation,
                                                                    SourceCodeParseOutcome outcome) {
        boolean passed = outcome.compatibilityProfiles().stream()
                .map(profile -> profile.effectiveVersion(expectation.subject()).orElse(""))
                .anyMatch(expectation.expectedValue()::equals);
        return result(expectation, passed, "versión " + expectation.subject() + "=" + expectation.expectedValue());
    }

    private SourceCodeCorpusExpectationResult parserBackend(SourceCodeCorpusExpectation expectation,
                                                             SourceCodeParseOutcome outcome) {
        boolean passed = outcome.parserExecutions().stream()
                .filter(trace -> trace.language().id().equalsIgnoreCase(expectation.subject()))
                .anyMatch(trace -> trace.backendId().equals(expectation.expectedValue()));
        return result(expectation, passed, "backend " + expectation.subject() + "=" + expectation.expectedValue());
    }

    private SourceCodeCorpusExpectationResult typePresent(SourceCodeCorpusExpectation expectation,
                                                           SourceCodeParseOutcome outcome) {
        boolean passed = findType(outcome, expectation.subject()) != null;
        return result(expectation, passed, "tipo " + expectation.subject());
    }

    private SourceCodeCorpusExpectationResult typeKind(SourceCodeCorpusExpectation expectation,
                                                        SourceCodeParseOutcome outcome) {
        ParsedCodeType type = findType(outcome, expectation.subject());
        boolean passed = type != null && type.kind().name().equals(expectation.expectedValue());
        return result(expectation, passed, "kind " + expectation.subject() + "=" + expectation.expectedValue());
    }

    private SourceCodeCorpusExpectationResult stereotype(SourceCodeCorpusExpectation expectation,
                                                          SourceCodeParseOutcome outcome) {
        ParsedCodeType type = findType(outcome, expectation.subject());
        boolean passed = type != null && type.hasStereotype(expectation.expectedValue());
        return result(expectation, passed, "stereotype " + expectation.subject() + "=" + expectation.expectedValue());
    }

    private SourceCodeCorpusExpectationResult frameworkFacet(SourceCodeCorpusExpectation expectation,
                                                             SourceCodeParseOutcome outcome) {
        ParsedCodeType type = findType(outcome, expectation.subject());
        boolean passed = type != null && type.hasFrameworkFacet(expectation.target(), expectation.expectedValue());
        return result(expectation, passed, "facet " + expectation.subject() + "="
                + expectation.target() + ":" + expectation.expectedValue());
    }

    private SourceCodeCorpusExpectationResult metadata(SourceCodeCorpusExpectation expectation,
                                                        SourceCodeParseOutcome outcome) {
        ParsedCodeType type = findType(outcome, expectation.subject());
        boolean passed = type != null && expectation.expectedValue().equals(type.metadata().get(expectation.qualifier()));
        return result(expectation, passed, "metadata " + expectation.subject() + "." + expectation.qualifier()
                + "=" + expectation.expectedValue());
    }

    private SourceCodeCorpusExpectationResult relation(SourceCodeCorpusExpectation expectation,
                                                        SourceCodeParseOutcome outcome) {
        ParsedCodeType source = findType(outcome, expectation.subject());
        ParsedCodeRelationKind kind = relationKind(expectation.qualifier());
        boolean passed = source != null && outcome.project().relations().stream()
                .filter(relation -> relation.sourceTypeId().equals(source.id()))
                .filter(relation -> kind == null || relation.kind() == kind)
                .anyMatch(relation -> targetMatches(relation, expectation.target(), outcome));
        return result(expectation, passed, "relación " + expectation.subject() + " -" + expectation.qualifier()
                + "-> " + expectation.target());
    }

    private SourceCodeCorpusExpectationResult warningAbsent(SourceCodeCorpusExpectation expectation,
                                                             SourceCodeParseOutcome outcome) {
        String fragment = expectation.subject().toLowerCase(java.util.Locale.ROOT);
        boolean passed = outcome.project().warnings().stream()
                .noneMatch(value -> value.toLowerCase(java.util.Locale.ROOT).contains(fragment));
        return result(expectation, passed, "warning ausente: " + expectation.subject());
    }

    private static ParsedCodeType findType(SourceCodeParseOutcome outcome, String name) {
        String normalized = name == null ? "" : name.strip();
        return outcome.project().types().stream()
                .filter(type -> type.id().equals(normalized)
                        || type.simpleName().equals(normalized)
                        || type.qualifiedName().equals(normalized)
                        || type.qualifiedName().endsWith("." + normalized))
                .findFirst().orElse(null);
    }

    private static boolean targetMatches(ParsedCodeRelation relation, String targetName,
                                         SourceCodeParseOutcome outcome) {
        String normalized = targetName == null ? "" : targetName.strip();
        if (relation.targetTypeName().equals(normalized)
                || relation.targetTypeName().endsWith("." + normalized)) return true;
        String resolvedId = relation.metadata().getOrDefault(
                com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys.TARGET_TYPE_ID, "");
        return outcome.project().typeById(resolvedId)
                .map(type -> type.simpleName().equals(normalized) || type.qualifiedName().equals(normalized))
                .orElse(false);
    }

    private static ParsedCodeRelationKind relationKind(String value) {
        try { return ParsedCodeRelationKind.valueOf(value); }
        catch (RuntimeException ignored) { return null; }
    }

    private static SourceCodeCorpusExpectationResult result(SourceCodeCorpusExpectation expectation,
                                                            boolean passed, String detail) {
        return new SourceCodeCorpusExpectationResult(expectation, passed, detail);
    }
}
