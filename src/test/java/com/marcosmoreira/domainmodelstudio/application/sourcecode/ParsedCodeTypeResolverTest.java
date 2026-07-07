package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ParsedCodeTypeResolverTest {
    private final ParsedCodeTypeResolver resolver = new ParsedCodeTypeResolver();

    @Test
    void shouldResolveByExplicitImportBeforeAmbiguousSimpleName() {
        ParsedCodeType orderService = type("com.acme.orders.OrderService", "OrderService", "com.acme.orders",
                List.of(ParsedCodeImport.simple("com.acme.shared.User")));
        ParsedCodeType sharedUser = type("com.acme.shared.User", "User", "com.acme.shared", List.of());
        ParsedCodeType legacyUser = type("com.acme.legacy.User", "User", "com.acme.legacy", List.of());

        ParsedCodeTypeResolution resolution = resolver.resolve(orderService, "User",
                List.of(orderService, sharedUser, legacyUser));

        assertTrue(resolution.isResolved());
        assertEquals(sharedUser.id(), resolution.targetOptional().orElseThrow().id());
        assertEquals("explicit-import", resolution.strategy());
    }

    @Test
    void shouldResolveSamePackageBeforeProjectWideSimpleName() {
        ParsedCodeType orderService = type("com.acme.orders.OrderService", "OrderService", "com.acme.orders", List.of());
        ParsedCodeType samePackageUser = type("com.acme.orders.User", "User", "com.acme.orders", List.of());
        ParsedCodeType sharedUser = type("com.acme.shared.User", "User", "com.acme.shared", List.of());

        ParsedCodeTypeResolution resolution = resolver.resolve(orderService, "User",
                List.of(orderService, samePackageUser, sharedUser));

        assertTrue(resolution.isResolved());
        assertEquals(samePackageUser.id(), resolution.targetOptional().orElseThrow().id());
        assertEquals("same-package", resolution.strategy());
    }

    @Test
    void shouldMarkSimpleNameAsAmbiguousWhenNoImportOrPackageDisambiguates() {
        ParsedCodeType orderService = type("com.acme.orders.OrderService", "OrderService", "com.acme.orders", List.of());
        ParsedCodeType sharedUser = type("com.acme.shared.User", "User", "com.acme.shared", List.of());
        ParsedCodeType legacyUser = type("com.acme.legacy.User", "User", "com.acme.legacy", List.of());

        ParsedCodeTypeResolution resolution = resolver.resolve(orderService, "User",
                List.of(orderService, sharedUser, legacyUser));

        assertFalse(resolution.isResolved());
        assertTrue(resolution.isAmbiguous());
        assertEquals(2, resolution.candidates().size());
        assertEquals(ParsedCodeTypeResolutionStatus.AMBIGUOUS, resolution.status());
    }

    @Test
    void shouldPreservePreResolvedTargetIdFromExistingRelationMetadata() {
        ParsedCodeType apiService = type("src.app.productos.ProductoApiService", "ProductoApiService",
                "src.app.productos", List.of());
        ParsedCodeType controller = type("com.acme.productos.ProductoController", "ProductoController",
                "com.acme.productos", List.of());
        ParsedCodeRelation relation = new ParsedCodeRelation("r1", apiService.id(), "ProductoController",
                ParsedCodeRelationKind.API_CALL, "Relación API ya inferida.",
                Map.of(ParsedCodeMetadataKeys.TARGET_TYPE_ID, controller.id()));

        ParsedCodeTypeResolution resolution = resolver.resolve(apiService, relation, List.of(apiService, controller));

        assertTrue(resolution.isResolved());
        assertEquals(controller.id(), resolution.targetOptional().orElseThrow().id());
        assertEquals("pre-resolved-metadata", resolution.strategy());
    }

    private ParsedCodeType type(String qualifiedName, String simpleName, String packageName, List<ParsedCodeImport> imports) {
        return new ParsedCodeType("root:" + qualifiedName, "root", "", qualifiedName, simpleName,
                ParsedCodeTypeKind.CLASS, Path.of(simpleName + ".java"), packageName, List.of(), List.of(),
                Map.of(ParsedCodeMetadataKeys.LANGUAGE, "java"), imports, null, List.of(), List.of(), List.of(),
                null, null);
    }
}
