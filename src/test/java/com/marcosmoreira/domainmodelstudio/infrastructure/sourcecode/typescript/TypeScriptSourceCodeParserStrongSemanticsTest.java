package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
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

class TypeScriptSourceCodeParserStrongSemanticsTest {
    private final TypeScriptSourceCodeParserAdapter parser = new TypeScriptSourceCodeParserAdapter();

    @TempDir
    Path tempDir;

    @Test
    void shouldPreserveAngularDecoratorArgumentsFacetsAndStereotypes() throws Exception {
        ParsedCodeProject result = parse("productos.component.ts", """
                import { Component, Injectable } from '@angular/core';

                @Injectable({ providedIn: 'root' })
                export class ProductosService {}

                @Component({
                    selector: 'app-productos',
                    standalone: true,
                    templateUrl: './productos.html'
                })
                export class ProductosComponent {}
                """);

        var service = result.types().stream().filter(type -> type.simpleName().equals("ProductosService"))
                .findFirst().orElseThrow();
        var component = result.types().stream().filter(type -> type.simpleName().equals("ProductosComponent"))
                .findFirst().orElseThrow();

        assertTrue(service.hasFrameworkFacet("angular", "Injectable"));
        assertTrue(service.hasStereotype("injectable"));
        assertTrue(service.annotationDetails().stream().anyMatch(annotation -> "'root'".equals(
                annotation.arguments().get("providedIn"))));

        assertTrue(component.hasFrameworkFacet("angular", "Component"));
        assertTrue(component.hasStereotype("component"));
        assertEquals("'app-productos'", component.metadata().get("angular.component.selector"));
        assertEquals("true", component.metadata().get("angular.component.standalone"));
        assertEquals("'./productos.html'", component.metadata().get("angular.component.templateUrl"));
    }

    @Test
    void shouldExtractConstructorParameterPropertiesAndDependencies() throws Exception {
        ParsedCodeProject result = parse("productos.service.ts", """
                import { Inject, Injectable } from '@angular/core';

                @Injectable({ providedIn: 'root' })
                export class ProductosService {
                    constructor(
                        private readonly repository: ProductoRepository,
                        http: HttpClient,
                        @Inject('TOKEN') protected tokenClient: TokenClient
                    ) {}
                }
                """);

        var service = result.types().stream().filter(type -> type.simpleName().equals("ProductosService"))
                .findFirst().orElseThrow();

        assertTrue(service.members().stream().anyMatch(member -> member.name().equals("repository")
                && member.kind() == ParsedCodeMemberKind.FIELD
                && member.visibility() == ParsedCodeVisibility.PRIVATE
                && member.hasModifier(ParsedCodeModifier.READONLY)
                && "true".equals(member.metadata().get("parameterProperty"))));
        assertTrue(service.members().stream().anyMatch(member -> member.name().equals("tokenClient")
                && member.visibility() == ParsedCodeVisibility.PROTECTED
                && member.annotationDetails().stream().anyMatch(annotation -> annotation.matches("Inject"))));
        assertFalse(service.members().stream().anyMatch(member -> member.name().equals("http")
                && member.kind() == ParsedCodeMemberKind.FIELD),
                "Un parámetro simple no debe inventarse como propiedad de clase.");

        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("ProductoRepository")
                && relation.metadata().getOrDefault("relationSourcePattern", "").equals("constructor-parameter-property")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("HttpClient")
                && relation.metadata().getOrDefault("relationSourcePattern", "").equals("constructor-parameter")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("TokenClient")));
    }

    @Test
    void shouldParseObjectTypeAliasesWithoutStoppingAtInnerSemicolonsAndAvoidGenericHeaderFalsePositives() throws Exception {
        ParsedCodeProject result = parse("producto.model.ts", """
                export type ProductoView = {
                    id: string;
                    producto: Producto;
                    categoria?: Categoria;
                };

                export type EstadoView = Activo | Inactivo
                export class ProductoGateway extends BaseGateway<Producto> implements CrudPort, AuditablePort {
                    buscar(filtro: ProductoFiltro): Promise<ProductoView> { throw new Error(); }
                }
                """);

        var alias = result.types().stream().filter(type -> type.simpleName().equals("ProductoView"))
                .findFirst().orElseThrow();
        assertTrue(result.types().stream().anyMatch(type -> type.simpleName().equals("EstadoView")));
        assertTrue(result.types().stream().anyMatch(type -> type.simpleName().equals("ProductoGateway")),
                "Un alias sin punto y coma no debe absorber la siguiente declaración.");
        assertEquals("object", alias.metadata().get("typeAliasForm"));
        assertTrue(alias.members().stream().anyMatch(member -> member.name().equals("id") && member.type().equals("string")));
        assertTrue(alias.members().stream().anyMatch(member -> member.name().equals("producto") && member.type().equals("Producto")));
        assertTrue(alias.members().stream().anyMatch(member -> member.name().equals("categoria")
                && member.type().equals("Categoria") && member.hasModifier(ParsedCodeModifier.OPTIONAL)));

        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.EXTENDS
                && relation.targetTypeName().equals("BaseGateway")));
        assertFalse(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.EXTENDS
                && relation.targetTypeName().equals("Producto")),
                "Un argumento genérico no debe confundirse con una superclase.");
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.IMPLEMENTS
                && relation.targetTypeName().equals("CrudPort")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.IMPLEMENTS
                && relation.targetTypeName().equals("AuditablePort")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("ProductoFiltro")));
        assertTrue(result.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("ProductoView")));
    }

    private ParsedCodeProject parse(String filename, String source) throws Exception {
        Path sourceFile = Files.createDirectories(tempDir.resolve("src/app/productos")).resolve(filename);
        Files.writeString(sourceFile, source);
        SourceRoot root = new SourceRoot("frontend-typescript", "Frontend TypeScript", tempDir, SourceRootKind.FRONTEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)));
        SourceFileCandidate candidate = new SourceFileCandidate(sourceFile, tempDir.relativize(sourceFile),
                SourceLanguage.TYPESCRIPT, root.id());
        return parser.parse(new SourceCodeParseRequest(root,
                SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.x"), List.of(candidate)));
    }
}
