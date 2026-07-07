package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaSourceCodeParserSemanticProfileTest {
    private final JavaSourceCodeParserAdapter parser = new JavaSourceCodeParserAdapter();

    @TempDir
    Path tempDir;

    @Test
    void shouldExposeSpringEndpointsLombokSyntheticConstructorAndRecordComponents() throws Exception {
        Path sourceFile = Files.createDirectories(tempDir.resolve("src/main/java/com/acme/productos"))
                .resolve("ProductoController.java");
        Files.writeString(sourceFile, """
                package com.acme.productos;

                @RestController
                @RequestMapping(path = "/api/productos")
                @RequiredArgsConstructor
                class ProductoController {
                    private final ProductoService service;

                    @GetMapping("/{id}")
                    ProductoResponse buscar(Long id) {
                        return null;
                    }

                    @PostMapping(path = "/")
                    ProductoResponse crear(CrearProductoRequest request) {
                        return null;
                    }
                }

                @Service
                class ProductoService {
                }

                record ProductoResponse(String id, Categoria categoria) {
                }

                class CrearProductoRequest {
                }

                class Categoria {
                }
                """);

        var result = parser.parse(parseRequest(sourceFile));

        assertTrue(result.warnings().isEmpty(), () -> "No se esperaban warnings Java: " + result.warnings());
        ParsedCodeType controller = type(result.types(), "ProductoController");
        assertTrue(controller.hasFrameworkFacet("spring", "rest-controller"));
        assertTrue(controller.hasFrameworkFacet("spring", "endpoint"));
        assertTrue(controller.hasStereotype("lombok"));
        assertTrue(controller.metadata().getOrDefault(ParsedCodeMetadataKeys.API_ENDPOINTS, "")
                .contains("GET /api/productos/{id}"));
        assertTrue(controller.metadata().getOrDefault(ParsedCodeMetadataKeys.API_ENDPOINTS, "")
                .contains("POST /api/productos"));

        ParsedCodeMember buscar = member(controller, "buscar");
        assertEquals("GET", buscar.metadata().get(ParsedCodeMetadataKeys.API_HTTP_METHOD));
        assertEquals("/{id}", buscar.metadata().get(ParsedCodeMetadataKeys.API_PATH));
        assertEquals("Long", buscar.metadata().get("parameterTypes"));

        assertTrue(controller.members().stream().anyMatch(member -> member.kind() == ParsedCodeMemberKind.CONSTRUCTOR
                && member.isSynthetic()
                && member.metadata().getOrDefault("generatedBy", "").equals("lombok")
                && member.metadata().getOrDefault("displayPolicy", "").equals("hide-by-default")));

        ParsedCodeType response = type(result.types(), "ProductoResponse");
        assertEquals(ParsedCodeTypeKind.RECORD, response.kind());
        assertTrue(response.hasFrameworkFacet("java", "record"));
        assertTrue(member(response, "categoria").metadata().getOrDefault("recordComponent", "false").equals("true"));
        assertTrue(member(response, "categoria").hasModifier(ParsedCodeModifier.FINAL));

        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("ProductoService")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("CrearProductoRequest")
                && relation.metadata().getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "")
                .equals("method-signature")));
    }

    @Test
    void shouldPreserveJpaOwnershipMultiplicityAndAnnotationArguments() throws Exception {
        Path sourceFile = Files.createDirectories(tempDir.resolve("src/main/java/com/acme/pedidos"))
                .resolve("Pedido.java");
        Files.writeString(sourceFile, """
                package com.acme.pedidos;

                import java.util.List;

                @Entity
                class Pedido {
                    @OneToMany(mappedBy = "pedido", orphanRemoval = true, cascade = CascadeType.ALL)
                    private List<PedidoLinea> lineas;

                    @ManyToOne(optional = false)
                    private Cliente cliente;

                    @Embedded
                    private Direccion direccion;
                }

                class PedidoLinea {
                }

                class Cliente {
                }

                @Embeddable
                class Direccion {
                }
                """);

        var result = parser.parse(parseRequest(sourceFile));

        ParsedCodeType pedido = type(result.types(), "Pedido");
        assertTrue(pedido.hasFrameworkFacet("jpa", "entity"));
        assertTrue(pedido.hasStereotype("jpa:entity"));

        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.COMPOSITION
                && relation.targetTypeName().equals("PedidoLinea")
                && relation.targetMultiplicity().label().equals("0..*")
                && relation.metadata().getOrDefault("jpa.mappedBy", "").equals("pedido")
                && relation.metadata().getOrDefault("jpa.orphanRemoval", "").equals("true")));

        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.AGGREGATION
                && relation.targetTypeName().equals("Cliente")
                && relation.targetMultiplicity().label().equals("1")
                && relation.metadata().getOrDefault("jpa.optional", "").equals("false")));

        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.COMPOSITION
                && relation.targetTypeName().equals("Direccion")
                && relation.metadata().getOrDefault("jpaAnnotation", "").equals("Embedded")));
    }

    private SourceCodeParseRequest parseRequest(Path sourceFile) {
        SourceRoot root = new SourceRoot("backend-java", "Backend Java", tempDir, SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
        SourceFileCandidate candidate = new SourceFileCandidate(sourceFile, tempDir.relativize(sourceFile),
                SourceLanguage.JAVA, root.id());
        return new SourceCodeParseRequest(root, SourceLanguageVersion.hinted(SourceLanguage.JAVA, "21"),
                List.of(candidate));
    }

    private ParsedCodeType type(List<ParsedCodeType> types, String simpleName) {
        return types.stream()
                .filter(type -> type.simpleName().equals(simpleName))
                .findFirst()
                .orElseThrow();
    }

    private ParsedCodeMember member(ParsedCodeType type, String name) {
        return type.members().stream()
                .filter(member -> member.name().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
