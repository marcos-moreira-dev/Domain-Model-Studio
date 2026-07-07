package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationDisplayPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertionStatus;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParsedCodeApiRelationEvidencePolicyTest {

    @Test
    void exactMethodAndPathMatchMustBeConfirmed() {
        ParsedCodeRelation relation = infer("GET /api/productos");

        assertEquals("exact", relation.metadata().get(ParsedCodeMetadataKeys.API_MATCH_KIND));
        assertEquals(SourceCodeSemanticAssertionStatus.CONFIRMED.name(),
                relation.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals(SourceCodeRelationDisplayPolicy.DEFAULT.name(),
                relation.metadata().get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
    }

    @Test
    void suffixOnlyRouteMatchMustRemainReviewOnlyCandidate() {
        ParsedCodeRelation relation = infer("GET /gateway/api/productos");

        assertEquals("suffix", relation.metadata().get(ParsedCodeMetadataKeys.API_MATCH_KIND));
        assertEquals(SourceCodeSemanticAssertionStatus.CANDIDATE.name(),
                relation.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals(SourceCodeRelationDisplayPolicy.REVIEW_ONLY.name(),
                relation.metadata().get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
    }

    private ParsedCodeRelation infer(String frontendRoute) {
        ParsedCodeType controller = type("backend", "ProductoController", ParsedCodeTypeRole.BACKEND_CONTROLLER,
                List.of(new ParsedCodeMember("listar", ParsedCodeMemberKind.METHOD, "listar", "List<Producto>",
                        "listar(): List<Producto>", ParsedCodeVisibility.PUBLIC,
                        List.of("@GetMapping(\"/productos\")"), Map.of())),
                List.of("@RestController", "@RequestMapping(\"/api\")"), Map.of());
        ParsedCodeType service = type("frontend", "ProductoApiService", ParsedCodeTypeRole.FRONTEND_SERVICE,
                List.of(), List.of(), Map.of(ParsedCodeMetadataKeys.API_CLIENT_ROUTES, frontendRoute));
        ParsedCodeProject project = new ParsedCodeProject("Api", List.of(
                new ParsedCodeSourceRoot("backend", "Backend", Path.of("backend"), SourceRootKind.BACKEND,
                        List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA))),
                new ParsedCodeSourceRoot("frontend", "Frontend", Path.of("frontend"), SourceRootKind.FRONTEND,
                        List.of(SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)))),
                List.of(), List.of(controller, service), List.of(), List.of());
        return new ParsedCodeApiRelationInferencePolicy().inferApiRelations(project).getFirst();
    }

    private ParsedCodeType type(String rootId, String simpleName, ParsedCodeTypeRole role,
                                List<ParsedCodeMember> members, List<String> annotations,
                                Map<String, String> extraMetadata) {
        Map<String, String> metadata = new java.util.LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.ROLE, role.id());
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, rootId.equals("backend") ? "java" : "typescript");
        metadata.put(ParsedCodeMetadataKeys.SOURCE_ROOT_KIND,
                rootId.equals("backend") ? "backend" : "frontend");
        metadata.putAll(extraMetadata);
        return new ParsedCodeType(rootId + ":" + simpleName, rootId, "", "com.acme." + simpleName,
                simpleName, ParsedCodeTypeKind.CLASS, Path.of(simpleName + ".txt"), "com.acme",
                members, annotations, metadata);
    }
}
