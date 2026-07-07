package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertionStatus;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SourceCodeRelationReviewFactoryTest {

    @Test
    void shouldExposeConfirmedAndCandidateRelationsWithoutPromotingCandidateToDefaultUml() {
        ParsedCodeProject project = new ParsedCodeProject("demo", List.of(), List.of(),
                List.of(type("order", "Order"), type("repo", "OrderRepository")),
                List.of(
                        relation("field", "order", "OrderRepository",
                                SourceCodeRelationInferencePolicy.fieldType("repository", "OrderRepository"), false),
                        relation("name", "order", "OrderRepository",
                                SourceCodeRelationInferencePolicy.namingConvention("Coincidencia nominal."), true)),
                List.of());

        List<SourceCodeRelationReview> reviews = new SourceCodeRelationReviewFactory().create(project);

        SourceCodeRelationReview confirmed = reviews.stream().filter(r -> r.relationId().equals("field")).findFirst().orElseThrow();
        SourceCodeRelationReview candidate = reviews.stream().filter(r -> r.relationId().equals("name")).findFirst().orElseThrow();
        assertEquals(SourceCodeSemanticAssertionStatus.CONFIRMED, confirmed.status());
        assertTrue(confirmed.visibleByDefault());
        assertEquals(SourceCodeSemanticAssertionStatus.CANDIDATE, candidate.status());
        assertTrue(candidate.requiresReview());
        assertFalse(candidate.visibleByDefault());
    }

    private static ParsedCodeType type(String id, String name) {
        return new ParsedCodeType(id, "root", "", name, name, ParsedCodeTypeKind.CLASS,
                Path.of(name + ".java"), "", List.of(), List.of(), Map.of());
    }

    private static ParsedCodeRelation relation(
            String id,
            String source,
            String target,
            com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertion assertion,
            boolean inferred
    ) {
        Map<String, String> metadata = SourceCodeRelationInferencePolicy.apply(
                inferred ? Map.of(ParsedCodeMetadataKeys.INFERRED, "true") : Map.of(), assertion);
        return new ParsedCodeRelation(id, source, target, ParsedCodeRelationKind.DEPENDENCY, "", metadata);
    }
}
