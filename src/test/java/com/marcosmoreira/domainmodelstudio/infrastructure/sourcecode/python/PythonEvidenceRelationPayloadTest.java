package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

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

class PythonEvidenceRelationPayloadTest {

    @TempDir
    Path tempDir;

    @Test
    void mapperAppliesTransversalEvidenceAndCollectionMultiplicity() throws Exception {
        Path file = Files.writeString(tempDir.resolve("models.py"), "class Service:\n    pass\n");
        Map<String, Object> span = Map.of("startLine", 1, "startColumn", 1, "endLine", 2, "endColumn", 9);
        Map<String, Object> relation = Map.ofEntries(
                Map.entry("id", "r-role"),
                Map.entry("sourceTypeId", "python:models.Service"),
                Map.entry("targetTypeName", "Role"),
                Map.entry("targetTypeRef", typeRef("Role", "Role")),
                Map.entry("kind", "ASSOCIATION"),
                Map.entry("description", "Tipo de atributo Python declarado en roles."),
                Map.entry("relativePath", "models.py"),
                Map.entry("metadata", Map.of(
                        "language", "python",
                        "relationSourcePattern", "instance-attribute-type",
                        "relationSourceMember", "roles",
                        "relationSourceType", "list[Role]")),
                Map.entry("sourceMultiplicity", multiplicity("1", "1", "1")),
                Map.entry("targetMultiplicity", multiplicity("0", "*", "0..*")),
                Map.entry("sourceSpan", span),
                Map.entry("confidence", "HIGH"));

        var project = new PythonAstPayloadMapper().map(request(file), result(payload(span, relation)));
        var mapped = project.relations().getFirst();

        assertEquals(ParsedCodeRelationKind.ASSOCIATION, mapped.kind());
        assertEquals("FIELD_TYPE", mapped.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("CONFIRMED", mapped.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals("0..*", mapped.targetMultiplicity().label());
        assertEquals("Role", mapped.targetTypeRef().simpleName());
        assertTrue(mapped.hasEvidence());
    }

    @Test
    void mapperKeepsConstructorAndMethodEvidenceDistinct() throws Exception {
        Path file = Files.writeString(tempDir.resolve("models.py"), "class Service:\n    pass\n");
        Map<String, Object> span = Map.of("startLine", 1, "startColumn", 1, "endLine", 2, "endColumn", 9);
        Map<String, Object> constructor = relation("r-repo", "Repository", "constructor-parameter", "repository", "HIGH", span);
        Map<String, Object> method = relation("r-order", "Order", "method-return", "find", "MEDIUM", span);

        var project = new PythonAstPayloadMapper().map(request(file), result(payload(span, constructor, method)));

        assertEquals("CONSTRUCTOR_PARAMETER", project.relations().get(0).metadata()
                .get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("METHOD_SIGNATURE", project.relations().get(1).metadata()
                .get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("MEDIUM", project.relations().get(1).metadata()
                .get(ParsedCodeMetadataKeys.RELATION_CONFIDENCE));
    }

    private SourceCodeParseRequest request(Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        var root = new SourceRoot("py", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        return new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, Path.of("models.py"), SourceLanguage.PYTHON, root.id())));
    }

    private static PythonAnalysisResult result(Map<String, Object> payload) {
        return new PythonAnalysisResult("req", new PythonEngineIdentity(
                PythonEngineProtocol.ENGINE_ID, "1.3.0-relations", "3.13.5",
                PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION),
                PythonAnalysisStatus.SUCCESS, List.of(), payload);
    }

    @SafeVarargs
    private static Map<String, Object> payload(Map<String, Object> span, Map<String, Object>... relations) {
        Map<String, Object> type = Map.ofEntries(
                Map.entry("id", "python:models.Service"), Map.entry("moduleId", "python-module:models"),
                Map.entry("qualifiedName", "models.Service"), Map.entry("simpleName", "Service"),
                Map.entry("kind", "CLASS"), Map.entry("relativePath", "models.py"), Map.entry("packageName", ""),
                Map.entry("members", List.of()), Map.entry("annotations", List.of()), Map.entry("imports", List.of()),
                Map.entry("modifiers", List.of()), Map.entry("stereotypes", List.of()),
                Map.entry("metadata", Map.of("language", "python")), Map.entry("sourceSpan", span),
                Map.entry("confidence", "HIGH"));
        return Map.of(
                "modules", List.of(Map.of("id", "python-module:models", "qualifiedName", "models",
                        "displayName", "models", "relativePath", "")),
                "types", List.of(type),
                "relations", List.of(relations));
    }

    private static Map<String, Object> relation(String id, String target, String pattern,
                                                 String member, String confidence, Map<String, Object> span) {
        return Map.ofEntries(
                Map.entry("id", id), Map.entry("sourceTypeId", "python:models.Service"),
                Map.entry("targetTypeName", target), Map.entry("targetTypeRef", typeRef(target, target)),
                Map.entry("kind", "DEPENDENCY"), Map.entry("description", "Relación tipada Python"),
                Map.entry("relativePath", "models.py"), Map.entry("metadata", Map.of(
                        "language", "python", "relationSourcePattern", pattern,
                        "relationSourceMember", member, "relationSourceType", target)),
                Map.entry("sourceMultiplicity", multiplicity("", "", "")),
                Map.entry("targetMultiplicity", multiplicity("", "", "")),
                Map.entry("sourceSpan", span), Map.entry("confidence", confidence));
    }

    private static Map<String, Object> typeRef(String raw, String simple) {
        return Map.of("rawText", raw, "simpleName", simple, "qualifiedName", simple,
                "typeArguments", List.of(), "arrayLike", false, "collectionLike", false, "optionalLike", false);
    }

    private static Map<String, Object> multiplicity(String lower, String upper, String label) {
        return Map.of("lowerBound", lower, "upperBound", upper, "label", label);
    }
}
