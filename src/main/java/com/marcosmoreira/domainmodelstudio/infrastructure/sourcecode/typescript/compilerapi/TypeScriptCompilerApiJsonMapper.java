package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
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
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSemanticPluginPipeline;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptTypeSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultExecutableSemanticPluginRuntimeFactory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptRelationSemanticSupport;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Convierte el protocolo JSON del proceso Node al modelo neutral V2. */
final class TypeScriptCompilerApiJsonMapper {
    private static final TypeScriptSemanticPluginPipeline SEMANTIC_PLUGINS = new TypeScriptSemanticPluginPipeline(
            new DefaultExecutableSemanticPluginRuntimeFactory().create()
                    .plugins(TypeScriptTypeSemanticPlugin.class, SourceLanguage.TYPESCRIPT));

    ParsedCodeProject map(SourceCodeParseRequest request, Object parsedJson) {
        Map<String, Object> root = object(parsedJson);
        String fatal = text(root.get("fatalError"));
        if (!fatal.isBlank()) {
            throw new IllegalStateException("TypeScript Compiler API falló: " + compact(fatal, 800));
        }
        String compilerVersion = text(root.get("compilerVersion"));
        Map<String, Object> projectContext = object(root.get("projectContext"));
        Map<String, ParsedCodeModule> modules = new LinkedHashMap<>();
        List<ParsedCodeType> types = new ArrayList<>();
        Map<String, String> typeIdByQualifiedName = new LinkedHashMap<>();

        for (Object rawType : array(root.get("types"))) {
            Map<String, Object> typeObject = object(rawType);
            Map<String, Object> typeContext = contextOrFallback(typeObject.get("projectContext"), projectContext);
            ParsedCodeType type = mapType(request, compilerVersion, typeContext, typeObject, modules);
            types.add(type);
            typeIdByQualifiedName.put(type.qualifiedName(), type.id());
        }

        List<ParsedCodeRelation> relations = new ArrayList<>();
        int relationIndex = 0;
        for (Object rawRelation : array(root.get("relations"))) {
            Map<String, Object> relationObject = object(rawRelation);
            String sourceQualifiedName = text(relationObject.get("sourceQualifiedName"));
            String sourceTypeId = typeIdByQualifiedName.getOrDefault(
                    sourceQualifiedName,
                    request.sourceRoot().id() + ":" + sourceQualifiedName
            );
            String target = text(relationObject.get("target"));
            if (sourceQualifiedName.isBlank() || target.isBlank()) {
                continue;
            }
            ParsedCodeRelationKind kind = enumValue(ParsedCodeRelationKind.class,
                    text(relationObject.get("kind")), ParsedCodeRelationKind.UNKNOWN);
            String description = text(relationObject.get("description"));
            String pattern = text(relationObject.get("pattern"));
            String member = text(relationObject.get("member"));
            Map<String, Object> relationContext = contextOrFallback(relationObject.get("projectContext"), projectContext);
            Map<String, String> metadata = baseMetadata(compilerVersion, relationContext);
            metadata.put(ParsedCodeMetadataKeys.RELATION_EVIDENCE, description);
            if (!pattern.isBlank()) metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, pattern);
            if (!member.isBlank()) metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, member);
            metadata.put(ParsedCodeMetadataKeys.RELATION_CONFIDENCE, ParsedCodeConfidence.HIGH.name());
            metadata = new LinkedHashMap<>(TypeScriptRelationSemanticSupport.ensureMetadata(
                    metadata, kind, description, target));
            ParsedCodeSourceSpan span = span(request, relationObject.get("span"), null);
            String id = sourceTypeId + ":" + kind.name().toLowerCase(Locale.ROOT) + ":"
                    + sanitize(target) + ":compiler-api:" + relationIndex++;
            relations.add(new ParsedCodeRelation(
                    id,
                    sourceTypeId,
                    target,
                    kind,
                    description,
                    Map.copyOf(metadata),
                    ParsedCodeTypeRef.fromRaw(target),
                    description.isBlank() ? List.of() : List.of(ParsedCodeRelationEvidence.of(description, ParsedCodeConfidence.HIGH)),
                    null,
                    null,
                    span,
                    ParsedCodeConfidence.HIGH
            ));
        }

        List<String> warnings = array(root.get("warnings")).stream()
                .map(TypeScriptCompilerApiJsonMapper::text)
                .filter(value -> !value.isBlank())
                .map(value -> "TypeScript Compiler API: " + value)
                .toList();
        return new ParsedCodeProject(
                request.sourceRoot().displayName(),
                List.of(ParsedCodeSourceRoot.from(request.sourceRoot())),
                List.copyOf(modules.values()),
                types,
                deduplicateRelations(relations),
                warnings
        );
    }

    private ParsedCodeType mapType(
            SourceCodeParseRequest request,
            String compilerVersion,
            Map<String, Object> projectContext,
            Map<String, Object> raw,
            Map<String, ParsedCodeModule> modules
    ) {
        String qualifiedName = text(raw.get("qualifiedName"));
        String simpleName = text(raw.get("simpleName"));
        String moduleName = text(raw.get("moduleName"));
        String relativePathText = text(raw.get("relativePath"));
        Path relativePath = relativePathText.isBlank() ? null : Path.of(relativePathText);
        String moduleDisplay = moduleName.isBlank() ? "default" : moduleName;
        String moduleId = request.sourceRoot().id() + ":" + sanitize(moduleDisplay);
        Path moduleRelativePath = relativePath == null ? null : relativePath.getParent();
        modules.putIfAbsent(moduleId, new ParsedCodeModule(
                moduleId,
                request.sourceRoot().id(),
                moduleName,
                moduleDisplay,
                moduleRelativePath
        ));
        String typeId = request.sourceRoot().id() + ":" + qualifiedName;
        Path sourcePath = relativePath == null ? request.sourceRoot().path() : request.sourceRoot().path().resolve(relativePath).normalize();
        List<ParsedCodeImport> imports = imports(request, raw.get("imports"), sourcePath);
        List<ParsedCodeAnnotation> annotations = annotations(request, raw.get("decorators"), sourcePath);
        TypeScriptTypeSemanticPlugin.Contribution angularSemantics = SEMANTIC_PLUGINS.enrich(
                annotations, imports, ParsedCodeConfidence.HIGH);
        List<ParsedCodeModifier> modifiers = modifiers(raw.get("modifiers"));
        Map<String, String> metadata = baseMetadata(compilerVersion, projectContext);
        metadata.put(ParsedCodeMetadataKeys.SOURCE_PATH, relativePathText);
        metadata.put(ParsedCodeMetadataKeys.ABSOLUTE_SOURCE_PATH, sourcePath.toAbsolutePath().normalize().toString());
        metadata.put(ParsedCodeMetadataKeys.SOURCE_ROOT_PATH, request.sourceRoot().path().toAbsolutePath().normalize().toString());
        metadata.put(ParsedCodeMetadataKeys.DECLARATION_KIND, text(raw.get("kind")));
        metadata.putAll(stringMap(raw.get("metadata")));
        metadata.putAll(angularSemantics.metadata());

        List<ParsedCodeMember> members = new ArrayList<>();
        int memberIndex = 0;
        for (Object rawMember : array(raw.get("members"))) {
            Map<String, Object> memberObject = object(rawMember);
            String name = text(memberObject.get("name"));
            ParsedCodeMemberKind kind = enumValue(ParsedCodeMemberKind.class,
                    text(memberObject.get("kind")), ParsedCodeMemberKind.UNKNOWN);
            String memberId = typeId + ":" + kind.name().toLowerCase(Locale.ROOT) + ":"
                    + sanitize(name) + ":" + memberIndex++;
            List<ParsedCodeAnnotation> memberAnnotations = annotations(request, memberObject.get("decorators"), sourcePath);
            List<ParsedCodeModifier> memberModifiers = modifiers(memberObject.get("modifiers"));
            Map<String, String> memberMetadata = baseMetadata(compilerVersion, projectContext);
            memberMetadata.put(ParsedCodeMetadataKeys.DECLARATION_KIND, kind.name().toLowerCase(Locale.ROOT));
            if (Boolean.TRUE.equals(memberObject.get("parameterProperty"))) {
                memberMetadata.put(ParsedCodeMetadataKeys.PARAMETER_PROPERTY, "true");
            }
            String type = text(memberObject.get("type"));
            members.add(new ParsedCodeMember(
                    memberId,
                    kind,
                    name,
                    type,
                    text(memberObject.get("signature")),
                    enumValue(ParsedCodeVisibility.class, text(memberObject.get("visibility")), ParsedCodeVisibility.UNKNOWN),
                    memberAnnotations.stream().map(ParsedCodeAnnotation::name).toList(),
                    Map.copyOf(memberMetadata),
                    ParsedCodeTypeRef.fromRaw(type),
                    memberAnnotations,
                    memberModifiers,
                    span(request, memberObject.get("span"), sourcePath),
                    ParsedCodeConfidence.HIGH
            ));
        }

        List<ParsedCodeFrameworkFacet> facets = angularSemantics.facets();
        List<String> stereotypes = angularSemantics.stereotypes();
        return new ParsedCodeType(
                typeId,
                request.sourceRoot().id(),
                moduleId,
                qualifiedName,
                simpleName,
                enumValue(ParsedCodeTypeKind.class, text(raw.get("kind")), ParsedCodeTypeKind.UNKNOWN),
                sourcePath,
                text(raw.get("packageName")),
                members,
                annotations.stream().map(ParsedCodeAnnotation::name).toList(),
                Map.copyOf(metadata),
                imports,
                annotations,
                modifiers,
                stereotypes,
                facets,
                span(request, raw.get("span"), sourcePath),
                ParsedCodeConfidence.HIGH
        );
    }

    private List<ParsedCodeImport> imports(SourceCodeParseRequest request, Object rawImports, Path sourcePath) {
        List<ParsedCodeImport> out = new ArrayList<>();
        for (Object rawImport : array(rawImports)) {
            Map<String, Object> value = object(rawImport);
            out.add(new ParsedCodeImport(
                    text(value.get("rawName")),
                    text(value.get("qualifiedName")),
                    text(value.get("alias")),
                    bool(value.get("wildcard")),
                    bool(value.get("staticImport")),
                    span(request, value.get("span"), sourcePath)
            ));
        }
        return List.copyOf(out);
    }

    private List<ParsedCodeAnnotation> annotations(SourceCodeParseRequest request, Object rawDecorators, Path sourcePath) {
        List<ParsedCodeAnnotation> out = new ArrayList<>();
        for (Object rawDecorator : array(rawDecorators)) {
            Map<String, Object> value = object(rawDecorator);
            out.add(new ParsedCodeAnnotation(
                    text(value.get("name")),
                    stringMap(value.get("arguments")),
                    text(value.get("rawText")),
                    span(request, value.get("span"), sourcePath)
            ));
        }
        return List.copyOf(out);
    }

    private List<ParsedCodeModifier> modifiers(Object rawModifiers) {
        LinkedHashSet<ParsedCodeModifier> out = new LinkedHashSet<>();
        for (Object raw : array(rawModifiers)) {
            ParsedCodeModifier.fromText(text(raw)).ifPresent(out::add);
        }
        return List.copyOf(out);
    }

    private Map<String, String> baseMetadata(String compilerVersion, Map<String, Object> projectContext) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, "typescript");
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, "typescript-compiler-api");
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, ParsedCodeConfidence.HIGH.name());
        if (compilerVersion != null && !compilerVersion.isBlank()) {
            metadata.put(ParsedCodeMetadataKeys.SOURCE_LANGUAGE_VERSION, compilerVersion.strip());
        }
        applyProjectContextMetadata(projectContext, metadata);
        return metadata;
    }

    private void applyProjectContextMetadata(Map<String, Object> projectContext, Map<String, String> metadata) {
        Map<String, Object> context = projectContext == null ? Map.of() : projectContext;
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE, text(context.get("mode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CONFIG_PATH, text(context.get("configPath")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_BASE_URL, text(context.get("baseUrl")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_JSX_MODE, text(context.get("jsxMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_MODULE_RESOLUTION, text(context.get("moduleResolution")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CONTEXT_FILE_COUNT, text(context.get("contextFileCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_SOLUTION_CONFIG_PATH, text(context.get("solutionConfigPath")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PROGRAM_CONTEXT_ID, text(context.get("programContextId")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PROGRAM_CONTEXT_COUNT, text(context.get("programContextCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE, text(context.get("referenceResolutionMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT, text(context.get("sourceRedirectCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_OUTPUT_COUNT, text(context.get("declarationOutputCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_UNBUILT_REFERENCE_COUNT, text(context.get("unbuiltReferenceCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_COMPOSITE_REFERENCE_COUNT, text(context.get("compositeReferenceCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_COHERENCE_POLICY, text(context.get("declarationCoherencePolicy")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE, text(context.get("declarationFreshnessMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_FRESH_DECLARATION_COUNT, text(context.get("freshDeclarationCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT, text(context.get("staleDeclarationCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_UNKNOWN_DECLARATION_FRESHNESS_COUNT, text(context.get("unknownDeclarationFreshnessCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_STALE_SOURCE_REDIRECT_COUNT, text(context.get("staleSourceRedirectCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_BUILD_GRAPH_MODE, text(context.get("buildGraphMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_TSBUILDINFO_COUNT, text(context.get("tsBuildInfoCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_USABLE_TSBUILDINFO_COUNT, text(context.get("usableTsBuildInfoCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CURRENT_BUILDINFO_SOURCE_COUNT, text(context.get("currentBuildInfoSourceCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CHANGED_BUILDINFO_SOURCE_COUNT, text(context.get("changedBuildInfoSourceCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_UNKNOWN_BUILDINFO_SOURCE_COUNT, text(context.get("unknownBuildInfoSourceCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_FRESHNESS_EVIDENCE_MODE, text(context.get("freshnessEvidenceMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE, text(context.get("transitiveInvalidationMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCED_MAP_EDGE_COUNT, text(context.get("referencedMapEdgeCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PUBLIC_SIGNATURE_CHANGED_COUNT, text(context.get("publicSignatureChangedCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PUBLIC_SIGNATURE_STABLE_COUNT, text(context.get("publicSignatureStableCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PUBLIC_SIGNATURE_UNKNOWN_COUNT, text(context.get("publicSignatureUnknownCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT, text(context.get("affectedFileCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVELY_AFFECTED_FILE_COUNT, text(context.get("transitivelyAffectedFileCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_STALE_DECLARATION_COUNT, text(context.get("transitiveStaleDeclarationCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_INVALIDATION_MODE, text(context.get("crossProjectInvalidationMode")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_DECLARATION_BRIDGE_COUNT, text(context.get("sourceDeclarationBridgeCount")));
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_AFFECTED_FILE_COUNT, text(context.get("crossProjectAffectedFileCount")));

        String affectedFilePaths = array(context.get("affectedFilePaths")).stream()
                .map(TypeScriptCompilerApiJsonMapper::text)
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_PATHS, affectedFilePaths);

        String crossProjectAffectedFilePaths = array(context.get("crossProjectAffectedFilePaths")).stream()
                .map(TypeScriptCompilerApiJsonMapper::text)
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_AFFECTED_FILE_PATHS, crossProjectAffectedFilePaths);

        String buildInfoPaths = array(context.get("tsBuildInfoPaths")).stream()
                .map(TypeScriptCompilerApiJsonMapper::text)
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_TSBUILDINFO_PATHS, buildInfoPaths);

        String references = array(context.get("projectReferences")).stream()
                .map(TypeScriptCompilerApiJsonMapper::text)
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_REFERENCES, references);

        Map<String, Object> aliases = object(context.get("pathAliases"));
        String aliasSummary = aliases.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + "=>" + array(entry.getValue()).stream()
                        .map(TypeScriptCompilerApiJsonMapper::text)
                        .filter(value -> !value.isBlank())
                        .reduce((left, right) -> left + "," + right)
                        .orElse(""))
                .filter(value -> !value.endsWith("=>"))
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
        putIfPresent(metadata, ParsedCodeMetadataKeys.TYPESCRIPT_PATH_ALIASES, aliasSummary);
    }

    private static Map<String, Object> contextOrFallback(Object candidate, Map<String, Object> fallback) {
        Map<String, Object> context = object(candidate);
        return context.isEmpty() ? fallback : context;
    }

    private static void putIfPresent(Map<String, String> metadata, String key, String value) {
        String normalized = value == null ? "" : value.strip();
        if (!normalized.isBlank()) metadata.put(key, normalized);
    }

    private ParsedCodeSourceSpan span(SourceCodeParseRequest request, Object rawSpan, Path sourcePath) {
        Map<String, Object> value = object(rawSpan);
        if (value.isEmpty()) return ParsedCodeSourceSpan.none();
        return new ParsedCodeSourceSpan(
                sourcePath,
                integer(value.get("startLine")),
                integer(value.get("startColumn")),
                integer(value.get("endLine")),
                integer(value.get("endColumn"))
        );
    }

    private List<ParsedCodeRelation> deduplicateRelations(List<ParsedCodeRelation> relations) {
        Map<String, ParsedCodeRelation> unique = new LinkedHashMap<>();
        for (ParsedCodeRelation relation : relations) {
            String key = relation.sourceTypeId() + "|" + relation.kind() + "|" + relation.targetTypeName() + "|"
                    + relation.metadata().getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "") + "|"
                    + relation.metadata().getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, "");
            unique.putIfAbsent(key, relation);
        }
        return List.copyOf(unique.values());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) out.put(String.valueOf(entry.getKey()), entry.getValue());
            return out;
        }
        return Map.of();
    }

    private static List<Object> array(Object value) {
        return value instanceof List<?> list ? new ArrayList<>(list) : List.of();
    }

    private static Map<String, String> stringMap(Object value) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : object(value).entrySet()) {
            String text = text(entry.getValue());
            if (!entry.getKey().isBlank() && !text.isBlank()) out.put(entry.getKey(), text);
        }
        return Map.copyOf(out);
    }

    private static String text(Object value) {
        if (value == null) return "";
        if (value instanceof String string) return string.strip();
        if (value instanceof Boolean bool) return Boolean.toString(bool);
        if (value instanceof Number number) {
            double numeric = number.doubleValue();
            return numeric == Math.rint(numeric) ? Long.toString((long) numeric) : number.toString();
        }
        return String.valueOf(value).strip();
    }

    private static boolean bool(Object value) {
        return value instanceof Boolean bool ? bool : Boolean.parseBoolean(text(value));
    }

    private static int integer(Object value) {
        if (value instanceof Number number) return number.intValue();
        try { return Integer.parseInt(text(value)); } catch (NumberFormatException ignored) { return -1; }
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, E fallback) {
        try { return Enum.valueOf(type, value == null ? "" : value.strip().toUpperCase(Locale.ROOT)); }
        catch (RuntimeException exception) { return fallback; }
    }

    private static String sanitize(String value) {
        String normalized = value == null ? "" : value.strip().replaceAll("[^A-Za-z0-9_.-]+", "-");
        return normalized.isBlank() ? "default" : normalized;
    }

    private static String compact(String value, int max) {
        String normalized = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        return normalized.length() <= max ? normalized : normalized.substring(0, Math.max(1, max - 3)) + "...";
    }
}
