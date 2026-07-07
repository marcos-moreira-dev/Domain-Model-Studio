package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

abstract class TypeScriptModelExtractorState extends TypeScriptTokenCursorSupport {
    TypeScriptModelExtractorState(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens) {
        super(sourceRoot, file, tokens);
    }
    TypeScriptModelExtractorState(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens, String source) {
        super(sourceRoot, file, tokens, source);
    }
    protected String readDecorator(int atIndex) {
        if (atIndex + 1 >= tokens.size() || !tokens.get(atIndex + 1).isIdentifier()) {
            return "";
        }
        StringBuilder out = new StringBuilder("@").append(tokens.get(atIndex + 1).text());
        int index = atIndex + 2;
        while (index + 1 < tokens.size() && tokens.get(index).is(".") && tokens.get(index + 1).isIdentifier()) {
            out.append('.').append(tokens.get(index + 1).text());
            index += 2;
        }
        return out.toString();
    }
    protected ParsedCodeModule moduleFor(String moduleName) {
        String display = moduleName.isBlank() ? "default" : moduleName;
        String id = sourceRoot.id() + ":" + sanitize(display);
        Path parent = file.relativePath().getParent();
        return modulesById.computeIfAbsent(id, key -> new ParsedCodeModule(key, sourceRoot.id(), moduleName, display, parent));
    }
    protected String moduleName() {
        Path parent = file.relativePath().getParent();
        return parent == null ? "" : parent.toString().replace('\\', '.').replace('/', '.');
    }
    protected void addRelation(ParsedCodeType source, String targetName, ParsedCodeRelationKind kind, String description) {
        addRelation(source, targetName, kind, description, relationMetadata(description));
    }

    protected void addRelation(ParsedCodeType source, String targetName, ParsedCodeRelationKind kind, String description,
                             Map<String, String> metadata) {
        if (targetName == null || targetName.isBlank() || targetName.equals(source.simpleName())) {
            return;
        }
        boolean duplicate = relations.stream().anyMatch(relation -> relation.sourceTypeId().equals(source.id())
                && relation.kind() == kind && relation.targetTypeName().equals(targetName)
                && relation.metadata().getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "")
                .equals((metadata == null ? Map.<String, String>of() : metadata)
                        .getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "")));
        if (duplicate) {
            return;
        }
        String id = source.id() + ":" + kind.name().toLowerCase() + ":" + sanitize(targetName) + ":" + relations.size();
        Map<String, String> baseMetadata = metadata == null ? relationMetadata(description) : metadata;
        relations.add(new ParsedCodeRelation(id, source.id(), targetName, kind, description,
                TypeScriptRelationSemanticSupport.ensureMetadata(baseMetadata, kind, description, targetName)));
    }

    protected Map<String, String> memberMetadata(String declarationKind) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, "typescript");
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, "typescript-structured-lexical-model-extractor");
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, "MEDIUM");
        metadata.put(ParsedCodeMetadataKeys.DECLARATION_KIND, declarationKind);
        return Map.copyOf(metadata);
    }

    protected Map<String, String> relationMetadata(String evidence) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, "typescript");
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, "typescript-structured-lexical-model-extractor");
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, "MEDIUM");
        metadata.put(ParsedCodeMetadataKeys.RELATION_EVIDENCE, evidence == null ? "" : evidence);
        return Map.copyOf(metadata);
    }
    protected String typeId(String qualifiedName) {
        return sourceRoot.id() + ":" + qualifiedName;
    }
    protected String memberId(String typeId, String kind, String name) {
        return typeId + ":" + kind + ":" + name;
    }
    protected static String sanitize(String value) {
        return value == null ? "default" : value.strip().replaceAll("[^A-Za-z0-9_.-]+", "-");
    }
    protected record MemberExtraction(List<ParsedCodeMember> members,
                                    List<ConstructorDependency> constructorDependencies) {
        protected MemberExtraction {
            members = List.copyOf(members == null ? List.of() : members);
            constructorDependencies = List.copyOf(constructorDependencies == null ? List.of() : constructorDependencies);
        }

        static MemberExtraction empty() {
            return new MemberExtraction(List.of(), List.of());
        }
    }

    protected record ConstructorDependency(String name, String type, boolean parameterProperty) {
    }

    protected record ConstructorParameter(String name,
                                        String type,
                                        ParsedCodeVisibility visibility,
                                        List<ParsedCodeModifier> modifiers,
                                        List<String> annotations,
                                        List<ParsedCodeAnnotation> annotationDetails,
                                        boolean parameterProperty,
                                        boolean injectionHint) {
        protected ConstructorParameter {
            name = name == null ? "" : name.strip();
            type = type == null ? "" : type.strip();
            visibility = visibility == null ? ParsedCodeVisibility.PUBLIC : visibility;
            modifiers = List.copyOf(modifiers == null ? List.of() : modifiers);
            annotations = List.copyOf(annotations == null ? List.of() : annotations);
            annotationDetails = List.copyOf(annotationDetails == null ? List.of() : annotationDetails);
        }
    }
}
