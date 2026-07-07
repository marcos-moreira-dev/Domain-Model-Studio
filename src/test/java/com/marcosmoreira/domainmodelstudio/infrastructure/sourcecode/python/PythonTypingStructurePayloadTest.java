package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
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

class PythonTypingStructurePayloadTest {

    @TempDir
    Path tempDir;

    @Test
    void mapsNestedTypingOptionalCollectionsAndForwardReferences() throws Exception {
        Path file = Files.writeString(tempDir.resolve("models.py"), "class Order:\n    pass\n");
        var project = new PythonAstPayloadMapper().map(request(file), result(payload(file)));
        var order = project.typeById("python:models.Order").orElseThrow();

        var tags = order.members().stream().filter(member -> member.name().equals("tags")).findFirst().orElseThrow();
        assertTrue(tags.typeRef().collectionLike());
        assertEquals("Customer", tags.typeRef().typeArguments().getFirst().simpleName());

        var owner = order.members().stream().filter(member -> member.name().equals("owner")).findFirst().orElseThrow();
        assertTrue(owner.typeRef().optionalLike());
        assertTrue(owner.hasModifier(ParsedCodeModifier.OPTIONAL));
        assertEquals(2, owner.typeRef().typeArguments().size());

        var customer = order.members().stream().filter(member -> member.name().equals("customer")).findFirst().orElseThrow();
        assertEquals("Customer", customer.typeRef().simpleName());
        assertFalse(customer.typeRef().optionalLike());
    }

    @Test
    void preservesConstructionMetadataDataclassNamedTupleAndTypeAlias() throws Exception {
        Path file = Files.writeString(tempDir.resolve("models.py"), "class Order:\n    pass\n");
        var project = new PythonAstPayloadMapper().map(request(file), result(payload(file)));
        var order = project.typeById("python:models.Order").orElseThrow();

        assertTrue(order.hasStereotype("dataclass"));
        assertEquals("true", order.metadata().get("python.dataclass"));
        assertEquals("T", order.metadata().get("python.typeParameters"));

        var repo = order.members().stream().filter(member -> member.name().equals("repo")).findFirst().orElseThrow();
        assertEquals(ParsedCodeMemberKind.FIELD, repo.kind());
        assertEquals("true", repo.metadata().get("python.instanceAttribute"));
        assertEquals("parameter-annotation", repo.metadata().get("python.typeEvidence"));
        assertEquals("Repository", repo.typeRef().simpleName());
        assertEquals("T", repo.typeRef().typeArguments().getFirst().simpleName());

        assertEquals(ParsedCodeTypeKind.RECORD,
                project.typeById("python:models.Point").orElseThrow().kind());
        assertEquals(ParsedCodeTypeKind.TYPE_ALIAS,
                project.typeById("python:models.CustomerId").orElseThrow().kind());
    }

    private SourceCodeParseRequest request(Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        var root = new SourceRoot("py", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        return new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, Path.of("models.py"), SourceLanguage.PYTHON, root.id())));
    }

    private static PythonAnalysisResult result(Map<String, Object> payload) {
        return new PythonAnalysisResult("req", new PythonEngineIdentity(
                PythonEngineProtocol.ENGINE_ID, "1.2.0-typing", "3.13.5",
                PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION),
                PythonAnalysisStatus.SUCCESS, List.of(), payload);
    }

    private static Map<String, Object> payload(Path ignored) {
        Map<String, Object> span = Map.of("startLine", 1, "startColumn", 1, "endLine", 2, "endColumn", 9);
        Map<String, Object> order = type("python:models.Order", "Order", "CLASS", List.of(
                field("customer", "Customer", typeRef("Customer", "Customer", false, false, List.of()), List.of(),
                        Map.of("python.dataclassField", "true"), span),
                field("tags", "list[Customer]", typeRef("list[Customer]", "list", true, false,
                        List.of(typeRef("Customer", "Customer", false, false, List.of()))), List.of(), Map.of(), span),
                field("owner", "Customer | None", typeRef("Customer | None", "Union", false, true,
                        List.of(typeRef("Customer", "Customer", false, false, List.of()),
                                typeRef("None", "None", false, true, List.of()))), List.of("OPTIONAL"), Map.of(), span),
                field("repo", "Repository[T]", typeRef("Repository[T]", "Repository", false, false,
                        List.of(typeRef("T", "T", false, false, List.of()))), List.of(),
                        Map.of("python.instanceAttribute", "true", "python.typeEvidence", "parameter-annotation"), span)
        ), List.of("dataclass"), Map.of("python.dataclass", "true", "python.typeParameters", "T"), span);
        Map<String, Object> point = type("python:models.Point", "Point", "RECORD", List.of(),
                List.of("namedtuple"), Map.of("python.namedTuple", "true"), span);
        Map<String, Object> alias = type("python:models.CustomerId", "CustomerId", "TYPE_ALIAS", List.of(),
                List.of("type-alias"), Map.of("python.aliasTarget", "str"), span);
        return Map.of(
                "modules", List.of(Map.of("id", "python-module:models", "qualifiedName", "models", "displayName", "models", "relativePath", "")),
                "types", List.of(order, point, alias),
                "relations", List.of());
    }

    private static Map<String, Object> type(String id, String simpleName, String kind,
                                             List<Object> members, List<String> stereotypes,
                                             Map<String, String> metadata, Map<String, Object> span) {
        return Map.ofEntries(
                Map.entry("id", id), Map.entry("moduleId", "python-module:models"),
                Map.entry("qualifiedName", "models." + simpleName), Map.entry("simpleName", simpleName),
                Map.entry("kind", kind), Map.entry("relativePath", "models.py"), Map.entry("packageName", ""),
                Map.entry("members", members), Map.entry("annotations", List.of()), Map.entry("imports", List.of()),
                Map.entry("modifiers", List.of()), Map.entry("stereotypes", stereotypes), Map.entry("metadata", metadata),
                Map.entry("sourceSpan", span), Map.entry("confidence", "HIGH"));
    }

    private static Map<String, Object> field(String name, String type, Map<String, Object> typeRef,
                                              List<String> modifiers, Map<String, String> metadata,
                                              Map<String, Object> span) {
        return Map.ofEntries(
                Map.entry("id", "m-" + name), Map.entry("kind", "FIELD"), Map.entry("name", name),
                Map.entry("type", type), Map.entry("typeRef", typeRef), Map.entry("signature", name + ": " + type),
                Map.entry("visibility", "PUBLIC"), Map.entry("annotations", List.of()),
                Map.entry("modifiers", modifiers), Map.entry("metadata", metadata),
                Map.entry("sourceSpan", span), Map.entry("confidence", "HIGH"));
    }

    private static Map<String, Object> typeRef(String raw, String simple, boolean collection,
                                                boolean optional, List<Object> arguments) {
        return Map.of(
                "rawText", raw, "simpleName", simple, "qualifiedName", simple,
                "typeArguments", arguments, "arrayLike", false,
                "collectionLike", collection, "optionalLike", optional);
    }
}
