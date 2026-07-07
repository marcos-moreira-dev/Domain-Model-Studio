package com.marcosmoreira.domainmodelstudio.regression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeToUmlClassDiagramMapper;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Red de seguridad del importador código → modelo neutral → UML Clases.
 *
 * <p>Este corpus no pretende cubrir todas las mejoras futuras. Congela el contrato mínimo que no debe romperse
 * antes de fortalecer los motores Java, TypeScript y el futuro motor Python.</p>
 */
class SourceCodeImportGoldenBaselineTest {

    @Test
    void shouldKeepGoldenSpringLombokJpaAngularApiBaselineStable() {
        ParsedCodeProject project = parseGoldenCorpus();

        assertTrue(project.warnings().stream().anyMatch(warning ->
                        warning.contains("TypeScript lexical/semantic extractor")
                                && warning.contains("sin versión explícita")),
                () -> "La degradación TypeScript debe seguir siendo explícita y auditable: " + project.warnings());
        assertFalse(project.warnings().stream().anyMatch(warning ->
                        warning.contains("No hay parser registrado") || warning.contains("[UNSUPPORTED]")),
                () -> "El corpus golden no debe quedar sin backend compatible: " + project.warnings());
        assertTrue(project.types().size() >= 9, "Debe importar backend, frontend y modelos del corpus base.");
        assertNoType(project, "ProductoControllerTest");
        assertNoType(project, "ProductoApiServiceSpec");

        ParsedCodeType controller = type(project, "ProductoController");
        assertEquals("jdk-javac-ast", controller.metadata().get(ParsedCodeMetadataKeys.PARSER_ENGINE));
        assertEquals(ParsedCodeConfidence.HIGH.name(), controller.metadata().get(ParsedCodeMetadataKeys.PARSER_CONFIDENCE));
        assertTrue(controller.annotations().contains("@RestController"));
        assertTrue(controller.hasFrameworkFacet("spring", "rest-controller") || controller.hasFrameworkFacet("spring", "endpoint")
                        || controller.metadata().getOrDefault(ParsedCodeMetadataKeys.FRAMEWORK_HINT, "").contains("spring:web"),
                "Spring Web debe conservarse como faceta semántica o metadata legacy.");

        ParsedCodeType entity = type(project, "Producto");
        assertTrue(entity.annotations().contains("@Entity"));
        assertTrue(entity.annotations().contains("@Data"));
        assertTrue(entity.metadata().getOrDefault(ParsedCodeMetadataKeys.FRAMEWORK_HINT, "").contains("jpa"));
        assertTrue(entity.metadata().getOrDefault(ParsedCodeMetadataKeys.FRAMEWORK_HINT, "").contains("lombok"));

        assertTrue(project.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.COMPOSITION
                        && relation.sourceTypeId().equals(entity.id())
                        && relation.targetTypeName().equals("ProductoDetalle")
                        && "true".equals(relation.metadata().get(ParsedCodeMetadataKeys.RESOLVED))
                        && "strong-lifecycle".equals(relation.metadata().get(ParsedCodeMetadataKeys.RELATION_OWNERSHIP_HINT))),
                "JPA/Lifecycle: Producto debe componer ProductoDetalle por OneToMany + orphanRemoval/cascade.");

        ParsedCodeType apiService = type(project, "ProductoApiService");
        assertEquals("typescript-structured-lexical-model-extractor",
                apiService.metadata().get(ParsedCodeMetadataKeys.PARSER_ENGINE));
        assertEquals(ParsedCodeConfidence.MEDIUM.name(), apiService.metadata().get(ParsedCodeMetadataKeys.PARSER_CONFIDENCE));
        assertEquals("angular:Injectable", apiService.metadata().get(ParsedCodeMetadataKeys.FRAMEWORK_HINT));
        assertTrue(apiService.metadata().getOrDefault(ParsedCodeMetadataKeys.API_CLIENT_ROUTES, "")
                .contains("GET /api/productos"));

        assertTrue(project.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.API_CALL
                        && relation.sourceTypeId().equals(apiService.id())
                        && relation.targetTypeName().equals("ProductoController")
                        && "exact".equals(relation.metadata().get(ParsedCodeMetadataKeys.API_MATCH_KIND))),
                "Integración: el servicio Angular debe enlazar con el controlador Spring por ruta HTTP.");
    }

    @Test
    void shouldMapGoldenBaselineToUmlClassDiagramWithoutLosingSemanticRoles() {
        ParsedCodeProject project = parseGoldenCorpus();
        UmlClassDiagramDocument document = new SourceCodeToUmlClassDiagramMapper().map(project);

        assertContainsClass(document, "ProductoController", UmlClassKind.CONTROLLER);
        assertContainsClass(document, "ProductoService", UmlClassKind.SERVICE);
        assertContainsClass(document, "ProductoRepository", UmlClassKind.REPOSITORY);
        assertContainsClass(document, "ProductoApiService", UmlClassKind.SERVICE);
        assertContainsClass(document, "ProductoListComponent", UmlClassKind.COMPONENT);
        assertContainsClass(document, "ProductoDto", UmlClassKind.DTO);
        assertTrue(document.relations().stream().anyMatch(relation -> relation.kind() == UmlRelationKind.COMPOSITION),
                "El diagrama UML debe conservar al menos una composición del corpus JPA.");
        assertTrue(document.relations().stream().anyMatch(relation -> relation.kind() == UmlRelationKind.DEPENDENCY
                        && relation.notes().contains("Endpoint: GET /api/productos")),
                "El diagrama UML debe conservar la dependencia API inferida frontend-backend.");
        assertFalse(document.notes().contains("Markdown generado por IA"),
                "La importación desde código no debe confundirse con el camino Markdown/IA.");
    }

    private ParsedCodeProject parseGoldenCorpus() {
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(),
                new SourceCodeParserRegistry(List.of(
                        new JavaSourceCodeParserAdapter(),
                        new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer());
        return useCase.parse(SourceCodeImportRequest.flexible(Path.of(
                "src/test/resources/source-import-corpus/fullstack-spring-angular")));
    }

    private ParsedCodeType type(ParsedCodeProject project, String simpleName) {
        return project.types().stream()
                .filter(type -> type.simpleName().equals(simpleName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró tipo esperado: " + simpleName));
    }

    private void assertNoType(ParsedCodeProject project, String simpleName) {
        assertTrue(project.types().stream().noneMatch(type -> type.simpleName().equals(simpleName)),
                "No debe importarse el tipo de prueba/generado: " + simpleName);
    }

    private void assertContainsClass(UmlClassDiagramDocument document, String displayName, UmlClassKind expectedKind) {
        assertTrue(document.classes().stream().anyMatch(node -> node.displayName().equals(displayName)
                        && node.kind() == expectedKind),
                "No se generó la clase UML esperada: " + displayName + " como " + expectedKind);
    }
}
