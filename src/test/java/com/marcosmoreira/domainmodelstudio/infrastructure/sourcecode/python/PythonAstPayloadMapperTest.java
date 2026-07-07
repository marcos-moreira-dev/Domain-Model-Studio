package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineIdentity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineProtocol;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PythonAstPayloadMapperTest {

    @TempDir
    Path tempDir;

    @Test
    void mapsClassesNestedTypesMembersImportsRelationsAndSpans() throws Exception {
        Path file = Files.writeString(tempDir.resolve("models.py"), "class Child(Base):\n    pass\n");
        var request = request(file);
        Map<String, Object> span = Map.of("startLine", 1, "startColumn", 1, "endLine", 2, "endColumn", 9);
        Map<String, Object> payload = Map.of(
                "modules", List.of(Map.of(
                        "id", "python-module:models", "qualifiedName", "models", "displayName", "models", "relativePath", "")),
                "types", List.of(
                        Map.ofEntries(
                                Map.entry("id", "python:models.Child"), Map.entry("moduleId", "python-module:models"),
                                Map.entry("qualifiedName", "models.Child"), Map.entry("simpleName", "Child"),
                                Map.entry("kind", "CLASS"), Map.entry("relativePath", "models.py"),
                                Map.entry("packageName", ""), Map.entry("metadata", Map.of("language", "python")),
                                Map.entry("annotations", List.of(Map.of("name", "decorator", "rawText", "@decorator", "arguments", Map.of(), "sourceSpan", span))),
                                Map.entry("imports", List.of(Map.of("rawName", "typing.Protocol", "qualifiedName", "typing.Protocol", "alias", "", "wildcard", false, "staticImport", false, "sourceSpan", span))),
                                Map.entry("modifiers", List.of("ABSTRACT")), Map.entry("stereotypes", List.of("abc")),
                                Map.entry("sourceSpan", span), Map.entry("confidence", "HIGH"),
                                Map.entry("members", List.of(
                                        Map.ofEntries(
                                                Map.entry("id", "m1"), Map.entry("kind", "METHOD"), Map.entry("name", "build"),
                                                Map.entry("type", "Child"), Map.entry("signature", "build() -> Child"),
                                                Map.entry("visibility", "PUBLIC"), Map.entry("annotations", List.of()),
                                                Map.entry("modifiers", List.of("STATIC")), Map.entry("metadata", Map.of("python.methodBinding", "static")),
                                                Map.entry("sourceSpan", span), Map.entry("confidence", "HIGH"))))),
                        Map.ofEntries(
                                Map.entry("id", "python:models.Child.Inner"), Map.entry("moduleId", "python-module:models"),
                                Map.entry("qualifiedName", "models.Child.Inner"), Map.entry("simpleName", "Inner"),
                                Map.entry("kind", "CLASS"), Map.entry("relativePath", "models.py"),
                                Map.entry("packageName", ""), Map.entry("metadata", Map.of("language", "python")),
                                Map.entry("annotations", List.of()), Map.entry("imports", List.of()),
                                Map.entry("modifiers", List.of()), Map.entry("stereotypes", List.of()),
                                Map.entry("sourceSpan", span), Map.entry("confidence", "HIGH"), Map.entry("members", List.of()))),
                "relations", List.of(Map.of(
                        "id", "r1", "sourceTypeId", "python:models.Child", "targetTypeName", "Base", "kind", "EXTENDS",
                        "description", "Herencia", "relativePath", "models.py",
                        "metadata", Map.of("relationEvidence", "python-base-class", "semanticAssertionStatus", "CONFIRMED"),
                        "sourceSpan", span, "confidence", "HIGH")));
        var result = new PythonAnalysisResult("req", identity(), PythonAnalysisStatus.SUCCESS, List.of(), payload);

        var project = new PythonAstPayloadMapper().map(request, result);

        assertEquals(2, project.types().size());
        var child = project.typeById("python:models.Child").orElseThrow();
        assertEquals(ParsedCodeTypeKind.CLASS, child.kind());
        assertTrue(child.hasModifier(ParsedCodeModifier.ABSTRACT));
        assertEquals(ParsedCodeMemberKind.METHOD, child.members().getFirst().kind());
        assertTrue(child.members().getFirst().hasModifier(ParsedCodeModifier.STATIC));
        assertEquals(1, child.imports().size());
        assertEquals(1, child.sourceSpan().startLine());
        assertEquals(ParsedCodeRelationKind.EXTENDS, project.relations().getFirst().kind());
        assertEquals(file.toAbsolutePath().normalize(), project.relations().getFirst().sourceSpan().sourcePath());
    }

    private SourceCodeParseRequest request(Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12");
        var root = new SourceRoot("py", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        return new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, Path.of("models.py"), SourceLanguage.PYTHON, root.id())));
    }

    private static PythonEngineIdentity identity() {
        return new PythonEngineIdentity(PythonEngineProtocol.ENGINE_ID, "1.1.0-ast", "3.13.5",
                PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION);
    }
}
