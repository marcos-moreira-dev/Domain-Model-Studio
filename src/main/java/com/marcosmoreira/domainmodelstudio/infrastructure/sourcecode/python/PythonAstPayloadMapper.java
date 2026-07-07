package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRef;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisDiagnostic;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisStatus;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Convierte el payload AST v1 a modelo neutral sin añadir semántica de frameworks. */
final class PythonAstPayloadMapper {

    ParsedCodeProject map(SourceCodeParseRequest request, PythonAnalysisResult result) {
        if (request == null || result == null) {
            throw new IllegalArgumentException("La conversión Python requiere request y result.");
        }
        if (result.status() == PythonAnalysisStatus.FAILED || result.status() == PythonAnalysisStatus.UNSUPPORTED) {
            throw new PythonEngineExecutionException(
                    PythonEngineFailureReason.INVALID_PROTOCOL,
                    "El worker Python no produjo un modelo estructural utilizable: " + result.status());
        }
        Map<String, Object> payload = result.payload();
        List<ParsedCodeModule> modules = mapModules(request, payload.get("modules"));
        List<ParsedCodeType> types = mapTypes(request, payload.get("types"));
        List<ParsedCodeRelation> relations = mapRelations(request, payload.get("relations"));
        List<String> warnings = result.diagnostics().stream().map(PythonAstPayloadMapper::warning).toList();
        return new ParsedCodeProject(
                request.sourceRoot().displayName(),
                List.of(ParsedCodeSourceRoot.from(request.sourceRoot())),
                modules,
                types,
                relations,
                warnings);
    }

    private static List<ParsedCodeModule> mapModules(SourceCodeParseRequest request, Object raw) {
        List<ParsedCodeModule> out = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(raw)) {
            Map<String, Object> map = MinimalJsonParser.object(item);
            out.add(new ParsedCodeModule(
                    required(map, "id"),
                    request.sourceRoot().id(),
                    text(map, "qualifiedName"),
                    text(map, "displayName"),
                    relativePath(text(map, "relativePath"))));
        }
        return List.copyOf(out);
    }

    private static List<ParsedCodeType> mapTypes(SourceCodeParseRequest request, Object raw) {
        List<ParsedCodeType> out = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(raw)) {
            Map<String, Object> map = MinimalJsonParser.object(item);
            String relative = text(map, "relativePath");
            Path sourcePath = resolveSource(request, relative);
            List<ParsedCodeAnnotation> annotations = annotations(sourcePath, map.get("annotations"));
            List<ParsedCodeMember> members = members(sourcePath, map.get("members"));
            Map<String, String> metadata = stringMap(map.get("metadata"));
            out.add(new ParsedCodeType(
                    required(map, "id"),
                    request.sourceRoot().id(),
                    text(map, "moduleId"),
                    required(map, "qualifiedName"),
                    required(map, "simpleName"),
                    enumValue(ParsedCodeTypeKind.class, text(map, "kind"), ParsedCodeTypeKind.UNKNOWN),
                    sourcePath,
                    text(map, "packageName"),
                    members,
                    annotations.stream().map(ParsedCodeAnnotation::name).toList(),
                    metadata,
                    imports(sourcePath, map.get("imports")),
                    annotations,
                    modifiers(map.get("modifiers")),
                    strings(map.get("stereotypes")),
                    List.of(),
                    span(sourcePath, map.get("sourceSpan")),
                    confidence(text(map, "confidence"))));
        }
        return List.copyOf(out);
    }

    private static List<ParsedCodeMember> members(Path sourcePath, Object raw) {
        List<ParsedCodeMember> out = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(raw)) {
            Map<String, Object> map = MinimalJsonParser.object(item);
            List<ParsedCodeAnnotation> annotations = annotations(sourcePath, map.get("annotations"));
            String type = text(map, "type");
            Map<String, String> metadata = stringMap(map.get("metadata"));
            out.add(new ParsedCodeMember(
                    required(map, "id"),
                    enumValue(ParsedCodeMemberKind.class, text(map, "kind"), ParsedCodeMemberKind.UNKNOWN),
                    required(map, "name"),
                    type,
                    text(map, "signature"),
                    enumValue(ParsedCodeVisibility.class, text(map, "visibility"), ParsedCodeVisibility.UNKNOWN),
                    annotations.stream().map(ParsedCodeAnnotation::name).toList(),
                    metadata,
                    typeRef(map.get("typeRef"), type),
                    annotations,
                    modifiers(map.get("modifiers")),
                    span(sourcePath, map.get("sourceSpan")),
                    confidence(text(map, "confidence"))));
        }
        return List.copyOf(out);
    }


    private static ParsedCodeTypeRef typeRef(Object raw, String fallbackRaw) {
        Map<String, Object> map = MinimalJsonParser.object(raw);
        if (map.isEmpty()) {
            return ParsedCodeTypeRef.fromRaw(fallbackRaw);
        }
        List<ParsedCodeTypeRef> arguments = MinimalJsonParser.array(map.get("typeArguments")).stream()
                .map(item -> typeRef(item, ""))
                .toList();
        String rawText = text(map, "rawText");
        return new ParsedCodeTypeRef(
                rawText.isBlank() ? fallbackRaw : rawText,
                text(map, "simpleName"),
                text(map, "qualifiedName"),
                arguments,
                bool(map.get("arrayLike")),
                bool(map.get("collectionLike")),
                bool(map.get("optionalLike")));
    }

    private static List<ParsedCodeRelation> mapRelations(SourceCodeParseRequest request, Object raw) {
        List<ParsedCodeRelation> out = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(raw)) {
            Map<String, Object> map = MinimalJsonParser.object(item);
            String target = required(map, "targetTypeName");
            ParsedCodeRelationKind kind = enumValue(
                    ParsedCodeRelationKind.class, text(map, "kind"), ParsedCodeRelationKind.UNKNOWN);
            String description = text(map, "description");
            Map<String, String> metadata = PythonRelationSemanticSupport.ensureMetadata(
                    stringMap(map.get("metadata")), kind, description, target);
            ParsedCodeSourceSpan sourceSpan = span(
                    resolveSource(request, text(map, "relativePath")), map.get("sourceSpan"));
            ParsedCodeConfidence confidence = relationConfidence(metadata, text(map, "confidence"));
            ParsedCodeTypeRef targetTypeRef = typeRef(map.get("targetTypeRef"), target);
            out.add(new ParsedCodeRelation(
                    required(map, "id"),
                    required(map, "sourceTypeId"),
                    target,
                    kind,
                    description,
                    metadata,
                    targetTypeRef,
                    List.of(new ParsedCodeRelationEvidence(
                            metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_EVIDENCE, "python-ast"),
                            metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, ""),
                            target,
                            sourceSpan,
                            confidence,
                            metadata)),
                    multiplicity(map.get("sourceMultiplicity")),
                    multiplicity(map.get("targetMultiplicity")),
                    sourceSpan,
                    confidence));
        }
        return List.copyOf(out);
    }

    private static ParsedCodeMultiplicity multiplicity(Object raw) {
        Map<String, Object> map = MinimalJsonParser.object(raw);
        if (map.isEmpty()) {
            return ParsedCodeMultiplicity.unknown();
        }
        return new ParsedCodeMultiplicity(
                MinimalJsonParser.string(map.get("lowerBound")),
                MinimalJsonParser.string(map.get("upperBound")),
                MinimalJsonParser.string(map.get("label")));
    }

    private static ParsedCodeConfidence relationConfidence(Map<String, String> metadata, String fallback) {
        ParsedCodeConfidence explicit = ParsedCodeConfidence.fromText(
                metadata.get(ParsedCodeMetadataKeys.RELATION_CONFIDENCE));
        return explicit == ParsedCodeConfidence.UNKNOWN ? confidence(fallback) : explicit;
    }

    private static List<ParsedCodeImport> imports(Path sourcePath, Object raw) {
        List<ParsedCodeImport> out = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(raw)) {
            Map<String, Object> map = MinimalJsonParser.object(item);
            out.add(new ParsedCodeImport(
                    text(map, "rawName"),
                    text(map, "qualifiedName"),
                    text(map, "alias"),
                    bool(map.get("wildcard")),
                    bool(map.get("staticImport")),
                    span(sourcePath, map.get("sourceSpan"))));
        }
        return List.copyOf(out);
    }

    private static List<ParsedCodeAnnotation> annotations(Path sourcePath, Object raw) {
        List<ParsedCodeAnnotation> out = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(raw)) {
            Map<String, Object> map = MinimalJsonParser.object(item);
            out.add(new ParsedCodeAnnotation(
                    text(map, "name"),
                    stringMap(map.get("arguments")),
                    text(map, "rawText"),
                    span(sourcePath, map.get("sourceSpan"))));
        }
        return List.copyOf(out);
    }

    private static List<ParsedCodeModifier> modifiers(Object raw) {
        return strings(raw).stream()
                .map(value -> enumValue(ParsedCodeModifier.class, value, ParsedCodeModifier.UNKNOWN))
                .filter(value -> value != ParsedCodeModifier.UNKNOWN)
                .toList();
    }

    private static ParsedCodeSourceSpan span(Path sourcePath, Object raw) {
        Map<String, Object> map = MinimalJsonParser.object(raw);
        if (map.isEmpty()) return sourcePath == null ? ParsedCodeSourceSpan.none() : new ParsedCodeSourceSpan(sourcePath, -1, -1, -1, -1);
        return new ParsedCodeSourceSpan(
                sourcePath,
                integer(map.get("startLine")),
                integer(map.get("startColumn")),
                integer(map.get("endLine")),
                integer(map.get("endColumn")));
    }

    private static Path resolveSource(SourceCodeParseRequest request, String relative) {
        Path root = request.sourceRoot().path().toAbsolutePath().normalize();
        if (relative.isBlank()) return root;
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) {
            throw new PythonEngineExecutionException(PythonEngineFailureReason.INVALID_PROTOCOL,
                    "El payload Python contiene una ruta fuera del source root.");
        }
        return resolved;
    }

    private static Path relativePath(String value) {
        return value.isBlank() ? Path.of("") : Path.of(value);
    }

    private static String warning(PythonAnalysisDiagnostic diagnostic) {
        String location = diagnostic.relativePath().isBlank() ? "" : " [" + diagnostic.relativePath()
                + (diagnostic.line() > 0 ? ":L" + diagnostic.line() : "") + "]";
        return diagnostic.code() + location + ": " + diagnostic.message();
    }

    private static Map<String, String> stringMap(Object raw) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : MinimalJsonParser.object(raw).entrySet()) {
            String value = entry.getValue() == null ? "" : entry.getValue().toString();
            out.put(entry.getKey(), value);
        }
        return Map.copyOf(out);
    }

    private static List<String> strings(Object raw) {
        return MinimalJsonParser.array(raw).stream()
                .map(MinimalJsonParser::string)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private static String text(Map<String, Object> map, String key) {
        return MinimalJsonParser.string(map.get(key)).strip();
    }

    private static String required(Map<String, Object> map, String key) {
        String value = text(map, key);
        if (value.isBlank()) throw new PythonEngineExecutionException(
                PythonEngineFailureReason.INVALID_PROTOCOL,
                "El payload Python requiere " + key + ".");
        return value;
    }

    private static int integer(Object value) {
        return value instanceof Number number ? number.intValue() : -1;
    }

    private static boolean bool(Object value) {
        return value instanceof Boolean flag && flag;
    }

    private static ParsedCodeConfidence confidence(String value) {
        ParsedCodeConfidence parsed = ParsedCodeConfidence.fromText(value);
        return parsed == ParsedCodeConfidence.UNKNOWN ? ParsedCodeConfidence.HIGH : parsed;
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(type, value.strip().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
