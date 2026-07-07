package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ParsedCodeApiEndpointMetadataInferenceTest {
    @Test
    void genericBackendEndpointMetadataParticipatesInCrossStackInference() {
        ParsedCodeType backend = new ParsedCodeType("py:api", "py", "", "api.routes", "routesModule",
                ParsedCodeTypeKind.CLASS, Path.of("routes.py"), "api", List.of(), List.of(), Map.of(
                        ParsedCodeMetadataKeys.LANGUAGE, "python",
                        ParsedCodeMetadataKeys.ROLE, ParsedCodeTypeRole.BACKEND_CONTROLLER.id(),
                        ParsedCodeMetadataKeys.API_ENDPOINTS, "GET /api/orders/{id};POST /api/orders"));
        ParsedCodeType frontend = new ParsedCodeType("ts:service", "ts", "", "app.ApiService", "ApiService",
                ParsedCodeTypeKind.CLASS, Path.of("api.service.ts"), "app", List.of(), List.of(), Map.of(
                        ParsedCodeMetadataKeys.LANGUAGE, "typescript",
                        ParsedCodeMetadataKeys.ROLE, ParsedCodeTypeRole.FRONTEND_SERVICE.id(),
                        ParsedCodeMetadataKeys.API_CLIENT_ROUTES, "GET /api/orders/${id}"));
        var project = new ParsedCodeProject("x", List.of(), List.of(), List.of(backend, frontend), List.of(), List.of());

        var relations = new ParsedCodeApiRelationInferencePolicy().inferApiRelations(project);
        assertEquals(1, relations.size());
        assertEquals("/api/orders/{}", relations.getFirst().metadata().get(ParsedCodeMetadataKeys.API_PATH));
        assertEquals("exact", relations.getFirst().metadata().get(ParsedCodeMetadataKeys.API_MATCH_KIND));
    }
}
