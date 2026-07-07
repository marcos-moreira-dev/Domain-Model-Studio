package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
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

class JavaSemanticEnricherContractTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldPreserveFrameworkBehaviorAndExposeSemanticProvenance() throws Exception {
        Path sourceFile = Files.createDirectories(tempDir.resolve("src/main/java/acme"))
                .resolve("PedidoController.java");
        Files.writeString(sourceFile, """
                package acme;
                import java.util.List;

                @RestController
                @RequestMapping("/api/pedidos")
                @RequiredArgsConstructor
                class PedidoController {
                    private final PedidoService service;

                    @GetMapping("/{id}")
                    Pedido buscar(Long id) { return null; }
                }

                @Service class PedidoService {}

                @Entity
                class Pedido {
                    @OneToMany(mappedBy = "pedido", orphanRemoval = true, cascade = CascadeType.ALL)
                    private List<Linea> lineas;

                    @ManyToOne(optional = false)
                    private Cliente cliente;
                }

                class Linea {}
                class Cliente {}
                """);

        SourceRoot root = new SourceRoot("backend-java", "Backend Java", tempDir, SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
        SourceFileCandidate candidate = new SourceFileCandidate(sourceFile, tempDir.relativize(sourceFile),
                SourceLanguage.JAVA, root.id());
        var result = new JavaSourceCodeParserAdapter().parse(new SourceCodeParseRequest(root,
                SourceLanguageVersion.hinted(SourceLanguage.JAVA, "21"), List.of(candidate)));

        var controller = result.types().stream().filter(type -> type.simpleName().equals("PedidoController"))
                .findFirst().orElseThrow();
        var springFacet = controller.frameworkFacets().stream()
                .filter(facet -> facet.framework().equals("spring") && facet.kind().equals("rest-controller"))
                .findFirst().orElseThrow();
        assertEquals("ANNOTATION", springFacet.attributes().get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("STRUCTURAL_SEMANTICS_SUPPORTED",
                springFacet.attributes().get(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL));
        assertTrue(controller.members().stream().anyMatch(member -> member.isSynthetic()
                && "lombok".equals(member.metadata().get("generatedBy"))));

        var pedido = result.types().stream().filter(type -> type.simpleName().equals("Pedido"))
                .findFirst().orElseThrow();
        var jpaFacet = pedido.frameworkFacets().stream()
                .filter(facet -> facet.framework().equals("jpa") && facet.kind().equals("entity"))
                .findFirst().orElseThrow();
        assertEquals("jpa-entity-relations", jpaFacet.attributes().get(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.COMPOSITION
                && relation.targetTypeName().equals("Linea")
                && relation.targetMultiplicity().label().equals("0..*")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.targetTypeName().equals("Cliente")
                && relation.targetMultiplicity().label().equals("1")));
    }
}
