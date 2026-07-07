package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Conserva semántica ya probada (rutas API y facetas Angular) como suplemento explícito del AST real.
 * Los miembros y relaciones estructurales del Compiler API siguen siendo la fuente primaria.
 */
public final class TypeScriptCompilerApiSupplementMerger {

    public ParsedCodeProject merge(SourceCodeParseRequest request, ParsedCodeProject primary) {
        ParsedCodeProject supplement = heuristicSupplement(request);
        Map<String, ParsedCodeType> supplementById = new LinkedHashMap<>();
        supplement.types().forEach(type -> supplementById.put(type.id(), type));

        List<ParsedCodeType> enrichedTypes = new ArrayList<>();
        for (ParsedCodeType type : primary.types()) {
            ParsedCodeType heuristic = supplementById.get(type.id());
            enrichedTypes.add(heuristic == null ? type : enrich(type, heuristic));
        }
        return new ParsedCodeProject(
                primary.projectName(),
                primary.sourceRoots(),
                mergeModules(primary.modules(), supplement.modules()),
                enrichedTypes,
                primary.relations(),
                mergeStrings(primary.warnings(), supplement.warnings())
        );
    }

    private ParsedCodeProject heuristicSupplement(SourceCodeParseRequest request) {
        Map<String, ParsedCodeModule> modules = new LinkedHashMap<>();
        List<ParsedCodeType> types = new ArrayList<>();
        List<ParsedCodeRelation> relations = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (SourceFileCandidate file : request.files()) {
            if (file.language() != SourceLanguage.TYPESCRIPT) continue;
            try {
                String source = Files.readString(file.absolutePath(), StandardCharsets.UTF_8);
                List<TypeScriptToken> tokens = TypeScriptLexicalSanitizer.tokenize(source);
                TypeScriptModelExtractor.Extraction extraction = new TypeScriptModelExtractor(
                        request.sourceRoot(), file, tokens, source).extract();
                extraction.modules().forEach(module -> modules.putIfAbsent(module.id(), module));
                types.addAll(extraction.types());
                relations.addAll(extraction.relations());
            } catch (IOException | RuntimeException exception) {
                warnings.add("Suplemento heurístico TypeScript omitido para " + file.relativePath() + ": "
                        + (exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage()));
            }
        }
        return new ParsedCodeProject(request.sourceRoot().displayName(), List.of(), List.copyOf(modules.values()), types, relations, warnings);
    }

    private ParsedCodeType enrich(ParsedCodeType primary, ParsedCodeType heuristic) {
        Map<String, String> metadata = new LinkedHashMap<>(primary.metadata());
        for (Map.Entry<String, String> entry : heuristic.metadata().entrySet()) {
            if (ParsedCodeMetadataKeys.PARSER_ENGINE.equals(entry.getKey())
                    || ParsedCodeMetadataKeys.PARSER_CONFIDENCE.equals(entry.getKey())
                    || ParsedCodeMetadataKeys.SOURCE_LANGUAGE_VERSION.equals(entry.getKey())) {
                continue;
            }
            metadata.putIfAbsent(entry.getKey(), entry.getValue());
        }
        if (heuristic.metadata().containsKey(ParsedCodeMetadataKeys.API_CLIENT_ROUTES)) {
            metadata.put(ParsedCodeMetadataKeys.API_CLIENT_ROUTES,
                    heuristic.metadata().get(ParsedCodeMetadataKeys.API_CLIENT_ROUTES));
            metadata.put("typescriptSupplement", "lexical-api-route-extractor");
        }
        return new ParsedCodeType(
                primary.id(),
                primary.sourceRootId(),
                primary.moduleId(),
                primary.qualifiedName(),
                primary.simpleName(),
                primary.kind(),
                primary.sourcePath(),
                primary.packageName(),
                primary.members().isEmpty() ? heuristic.members() : primary.members(),
                mergeStrings(primary.annotations(), heuristic.annotations()),
                Map.copyOf(metadata),
                mergeImports(primary.imports(), heuristic.imports()),
                mergeAnnotations(primary.annotationDetails(), heuristic.annotationDetails()),
                primary.modifiers(),
                mergeStrings(primary.stereotypes(), heuristic.stereotypes()),
                mergeFacets(primary.frameworkFacets(), heuristic.frameworkFacets()),
                primary.sourceSpan(),
                primary.confidence()
        );
    }

    private List<ParsedCodeModule> mergeModules(List<ParsedCodeModule> a, List<ParsedCodeModule> b) {
        Map<String, ParsedCodeModule> out = new LinkedHashMap<>();
        for (ParsedCodeModule value : a) out.put(value.id(), value);
        for (ParsedCodeModule value : b) out.putIfAbsent(value.id(), value);
        return List.copyOf(out.values());
    }

    private List<ParsedCodeImport> mergeImports(List<ParsedCodeImport> a, List<ParsedCodeImport> b) {
        Map<String, ParsedCodeImport> out = new LinkedHashMap<>();
        for (ParsedCodeImport value : a) out.put(importKey(value), value);
        for (ParsedCodeImport value : b) out.putIfAbsent(importKey(value), value);
        return List.copyOf(out.values());
    }

    private String importKey(ParsedCodeImport value) {
        return value.qualifiedName() + "|" + value.alias() + "|" + value.wildcard();
    }

    private List<ParsedCodeAnnotation> mergeAnnotations(List<ParsedCodeAnnotation> a, List<ParsedCodeAnnotation> b) {
        Map<String, ParsedCodeAnnotation> out = new LinkedHashMap<>();
        for (ParsedCodeAnnotation value : a) out.put(value.name() + "|" + value.rawText(), value);
        for (ParsedCodeAnnotation value : b) out.putIfAbsent(value.name() + "|" + value.rawText(), value);
        return List.copyOf(out.values());
    }

    private List<ParsedCodeFrameworkFacet> mergeFacets(List<ParsedCodeFrameworkFacet> a, List<ParsedCodeFrameworkFacet> b) {
        Map<String, ParsedCodeFrameworkFacet> out = new LinkedHashMap<>();
        for (ParsedCodeFrameworkFacet value : a) out.put(value.framework() + "|" + value.kind(), value);
        for (ParsedCodeFrameworkFacet value : b) out.putIfAbsent(value.framework() + "|" + value.kind(), value);
        return List.copyOf(out.values());
    }

    private List<String> mergeStrings(List<String> a, List<String> b) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (a != null) out.addAll(a);
        if (b != null) out.addAll(b);
        return List.copyOf(out);
    }
}
