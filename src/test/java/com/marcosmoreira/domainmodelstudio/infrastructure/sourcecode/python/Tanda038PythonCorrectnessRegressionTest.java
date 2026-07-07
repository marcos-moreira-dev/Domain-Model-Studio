package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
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
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Regresiones de exactitud Python cerradas antes de congelar los goldens de Tanda 038. */
class Tanda038PythonCorrectnessRegressionTest {
    private static final Path CORPUS = Path.of("src/test/resources/source-import-corpus/golden-snapshots-v2/python");

    @Test
    void genericProtocolPep695AndRelativeImportsShouldKeepCorrectSemantics() throws Exception {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        SourceRoot root = new SourceRoot("py", "Python", CORPUS, SourceRootKind.BACKEND, List.of(version));
        var parser = new PythonEngineContractSourceCodeParserAdapter();
        Assumptions.assumeTrue(parser.supports(SourceLanguage.PYTHON, version),
                "Requiere runtime Python capaz de analizar sintaxis 3.13.");

        List<SourceFileCandidate> files;
        try (var stream = Files.walk(CORPUS)) {
            files = stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".py"))
                    .sorted()
                    .map(path -> new SourceFileCandidate(path, CORPUS.relativize(path), SourceLanguage.PYTHON, root.id()))
                    .toList();
        }
        var project = new ParsedCodeProjectNormalizer().normalize(
                parser.parse(new SourceCodeParseRequest(root, version, files)));

        var protocol = project.types().stream()
                .filter(type -> type.simpleName().equals("Repository"))
                .findFirst().orElseThrow();
        assertEquals(ParsedCodeTypeKind.INTERFACE, protocol.kind(), "Protocol[T] debe conservar semántica de interfaz.");
        assertTrue(protocol.hasStereotype("protocol"));

        assertFalse(project.relations().stream().anyMatch(relation -> relation.targetTypeName().equals("X")),
                "El parámetro local PEP 695 X no debe inventarse como tipo de dominio.");

        var userService = project.types().stream()
                .filter(type -> type.simpleName().equals("UserService"))
                .findFirst().orElseThrow();
        var relativeImport = userService.imports().stream()
                .filter(importItem -> importItem.rawName().equals(".models.User"))
                .findFirst().orElseThrow();
        assertEquals("shop.models.User", relativeImport.qualifiedName());

        var userRelation = project.relations().stream()
                .filter(relation -> relation.sourceTypeId().equals(userService.id()))
                .filter(relation -> relation.targetTypeName().equals("User"))
                .findFirst().orElseThrow();
        assertEquals("true", userRelation.metadata().get(ParsedCodeMetadataKeys.RESOLVED));
        assertEquals("python:shop.models.User", userRelation.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertEquals("explicit-import", userRelation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY));
    }
}
