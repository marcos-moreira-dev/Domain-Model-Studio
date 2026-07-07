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
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultExecutableSemanticPluginRuntimeFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extrae un modelo neutral desde tokens TypeScript de forma aislada del dominio UML. */
final class TypeScriptModelExtractor extends TypeScriptModelExtractorSemantics {
    private static final String OPEN_BRACE = "{";
    private static final TypeScriptSemanticPluginPipeline SEMANTIC_PLUGINS = new TypeScriptSemanticPluginPipeline(
            new DefaultExecutableSemanticPluginRuntimeFactory().create()
                    .plugins(TypeScriptTypeSemanticPlugin.class, SourceLanguage.TYPESCRIPT));
    TypeScriptModelExtractor(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens) {
        super(sourceRoot, file, tokens);
    }

    TypeScriptModelExtractor(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens, String source) {
        super(sourceRoot, file, tokens, source);
    }

    Extraction extract() {
        List<ParsedCodeImport> imports = importsForFile();
        List<TypeScriptDecoratorDescriptor> pendingDecorators = new ArrayList<>();
        int index = 0;
        while (index < tokens.size()) {
            TypeScriptToken token = tokens.get(index);
            if (token.is("@")) {
                TypeScriptDecoratorDescriptor decorator = TypeScriptDecoratorExtractor.read(source, tokens, index);
                if (!decorator.name().isBlank()) {
                    pendingDecorators.add(decorator);
                }
                index = Math.max(index + 1, decorator.nextTokenIndex());
            } else if (isSkippableModifier(token.text())) {
                index++;
            } else if (isTypeDeclaration(token.text())) {
                index = parseDeclaration(index, pendingDecorators, imports);
                pendingDecorators = new ArrayList<>();
            } else {
                pendingDecorators = new ArrayList<>();
                index++;
            }
        }
        return new Extraction(List.copyOf(modulesById.values()), List.copyOf(types), List.copyOf(relations));
    }

    private int parseDeclaration(int start, List<TypeScriptDecoratorDescriptor> decorators, List<ParsedCodeImport> imports) {
        String keyword = tokens.get(start).text();
        ParsedCodeTypeKind kind = kindFor(keyword);
        int nameIndex = nextIdentifier(start + 1);
        if (nameIndex < 0) {
            return start + 1;
        }
        String simpleName = tokens.get(nameIndex).text();
        int bodyStart = findBodyStart(nameIndex + 1, keyword);
        int bodyEnd = bodyStart >= 0 && kind != ParsedCodeTypeKind.TYPE_ALIAS ? findMatching(bodyStart, "{", "}") : -1;
        int aliasEnd = kind == ParsedCodeTypeKind.TYPE_ALIAS && bodyStart >= 0 ? findAliasEndBalanced(bodyStart + 1) : -1;
        int aliasObjectStart = kind == ParsedCodeTypeKind.TYPE_ALIAS && bodyStart >= 0 ? firstTokenAfter(bodyStart) : -1;
        int aliasObjectEnd = aliasObjectStart >= 0 && aliasObjectStart < tokens.size() && tokens.get(aliasObjectStart).is(OPEN_BRACE)
                ? findMatching(aliasObjectStart, "{", "}") : -1;

        String moduleName = moduleName();
        ParsedCodeModule module = moduleFor(moduleName);
        String qualifiedName = moduleName.isBlank() ? simpleName : moduleName + "." + simpleName;
        String typeId = typeId(qualifiedName);

        MemberExtraction memberExtraction;
        if (kind == ParsedCodeTypeKind.TYPE_ALIAS && aliasObjectEnd > aliasObjectStart) {
            memberExtraction = membersFor(typeId, simpleName, aliasObjectStart + 1, aliasObjectEnd, kind);
        } else if (bodyStart >= 0 && bodyEnd > bodyStart) {
            memberExtraction = membersFor(typeId, simpleName, bodyStart + 1, bodyEnd, kind);
        } else {
            memberExtraction = MemberExtraction.empty();
        }

        List<String> annotationNames = decorators.stream()
                .map(TypeScriptDecoratorDescriptor::annotationName)
                .filter(value -> !value.isBlank())
                .toList();
        List<ParsedCodeAnnotation> annotationDetails = decorators.stream()
                .map(TypeScriptDecoratorDescriptor::toAnnotation)
                .toList();
        TypeScriptTypeSemanticPlugin.Contribution angularSemantics = SEMANTIC_PLUGINS.enrich(
                annotationDetails, imports, ParsedCodeConfidence.MEDIUM);
        Map<String, String> metadata = typeMetadata(keyword, simpleName, bodyStart, bodyEnd, angularSemantics,
                abstractModifierBefore(start));
        if (kind == ParsedCodeTypeKind.TYPE_ALIAS) {
            metadata = withMetadata(metadata, ParsedCodeMetadataKeys.TYPE_ALIAS_FORM,
                    aliasObjectEnd > aliasObjectStart ? "object" : "expression");
        }
        List<ParsedCodeModifier> typeModifiers = abstractModifierBefore(start)
                ? List.of(ParsedCodeModifier.ABSTRACT)
                : List.of();
        List<ParsedCodeFrameworkFacet> frameworkFacets = angularSemantics.facets();
        List<String> stereotypes = angularSemantics.stereotypes();

        ParsedCodeType type = new ParsedCodeType(typeId, sourceRoot.id(), module.id(), qualifiedName, simpleName,
                kind, file.relativePath(), moduleName, memberExtraction.members(), annotationNames, metadata, imports,
                annotationDetails, typeModifiers, stereotypes, frameworkFacets, null, ParsedCodeConfidence.MEDIUM);
        types.add(type);
        collectHeaderRelations(type, nameIndex + 1, kind == ParsedCodeTypeKind.TYPE_ALIAS
                ? Math.max(nameIndex + 1, bodyStart)
                : bodyStart < 0 ? tokens.size() : bodyStart);
        collectAssociationRelations(type, memberExtraction.members());
        collectConstructorDependencies(type, memberExtraction.constructorDependencies());
        collectCallableDependencies(type, memberExtraction.members());

        if (kind == ParsedCodeTypeKind.TYPE_ALIAS && bodyStart >= 0) {
            int effectiveAliasEnd = aliasEnd < 0 ? tokens.size() : aliasEnd;
            collectAliasAssociations(type, bodyStart + 1, effectiveAliasEnd);
            return effectiveAliasEnd < tokens.size() ? effectiveAliasEnd + 1 : effectiveAliasEnd;
        }
        return bodyEnd > bodyStart ? bodyEnd + 1 : Math.max(nameIndex + 1, start + 1);
    }

    private MemberExtraction membersFor(String typeId, String ownerSimpleName, int start, int end,
                                        ParsedCodeTypeKind typeKind) {
        List<ParsedCodeMember> members = new ArrayList<>();
        List<ConstructorDependency> constructorDependencies = new ArrayList<>();
        int index = start;
        while (index < end) {
            index = skipMemberSeparators(index, end);
            if (index >= end) {
                break;
            }
            int next = parseMember(typeId, ownerSimpleName, index, end, typeKind, members, constructorDependencies);
            index = Math.max(next, index + 1);
        }
        return new MemberExtraction(List.copyOf(members), List.copyOf(constructorDependencies));
    }

    private int parseMember(String typeId, String ownerSimpleName, int start, int end, ParsedCodeTypeKind ownerKind,
                            List<ParsedCodeMember> members, List<ConstructorDependency> constructorDependencies) {
        List<TypeScriptDecoratorDescriptor> decorators = new ArrayList<>();
        int index = start;
        while (index < end && tokens.get(index).is("@")) {
            TypeScriptDecoratorDescriptor decorator = TypeScriptDecoratorExtractor.read(source, tokens, index);
            if (!decorator.name().isBlank()) {
                decorators.add(decorator);
            }
            index = Math.max(index + 1, decorator.nextTokenIndex());
        }
        ParsedCodeVisibility visibility = ParsedCodeVisibility.PUBLIC;
        List<ParsedCodeModifier> modifiers = new ArrayList<>();
        while (index < end && isMemberModifier(tokens.get(index).text())) {
            String modifier = tokens.get(index).text();
            visibility = visibilityFromModifier(modifier, visibility);
            ParsedCodeModifier.fromText(modifier).ifPresent(value -> {
                if (!modifiers.contains(value)) {
                    modifiers.add(value);
                }
            });
            index++;
        }
        if (index >= end || !tokens.get(index).isIdentifier()) {
            return advanceToMemberBoundary(index, end);
        }
        String name = tokens.get(index).text();
        List<String> annotationNames = decorators.stream().map(TypeScriptDecoratorDescriptor::annotationName).toList();
        List<ParsedCodeAnnotation> annotationDetails = decorators.stream().map(TypeScriptDecoratorDescriptor::toAnnotation).toList();
        if ("constructor".equals(name)) {
            return parseConstructorMember(typeId, ownerSimpleName, index, end, visibility,
                    modifiers, annotationNames, annotationDetails, members, constructorDependencies);
        }
        int next = index + 1;
        boolean optional = next < end && tokens.get(next).is("?");
        if (optional) {
            if (!modifiers.contains(ParsedCodeModifier.OPTIONAL)) {
                modifiers.add(ParsedCodeModifier.OPTIONAL);
            }
            next++;
        }
        if (next < end && tokens.get(next).is("(")) {
            members.add(new ParsedCodeMember(memberId(typeId, "method", name), ParsedCodeMemberKind.METHOD,
                    name, returnTypeAfterCallable(next, end), signatureFrom(index, end), visibility, annotationNames,
                    memberMetadata("method"), null, annotationDetails, List.copyOf(modifiers), null,
                    ParsedCodeConfidence.MEDIUM));
            return advanceAfterCallable(index, end);
        }
        String typeExpression = typeAfterColon(next, end);
        ParsedCodeMemberKind memberKind = ownerKind == ParsedCodeTypeKind.INTERFACE || ownerKind == ParsedCodeTypeKind.TYPE_ALIAS
                ? ParsedCodeMemberKind.PROPERTY
                : ParsedCodeMemberKind.FIELD;
        members.add(new ParsedCodeMember(memberId(typeId, memberKind.name().toLowerCase(), name), memberKind,
                name, typeExpression, propertySignature(name, typeExpression), visibility, annotationNames,
                memberMetadata(memberKind.name().toLowerCase()), null, annotationDetails, List.copyOf(modifiers), null,
                ParsedCodeConfidence.MEDIUM));
        return advanceToMemberBoundary(index, end);
    }

    private int parseConstructorMember(
            String typeId,
            String ownerSimpleName,
            int index,
            int end,
            ParsedCodeVisibility visibility,
            List<ParsedCodeModifier> modifiers,
            List<String> annotationNames,
            List<ParsedCodeAnnotation> annotationDetails,
            List<ParsedCodeMember> members,
            List<ConstructorDependency> constructorDependencies
    ) {
        int openParen = index + 1 < end && tokens.get(index + 1).is("(") ? index + 1 : -1;
        List<ConstructorParameter> parameters = openParen >= 0 ? constructorParameters(openParen, end) : List.of();
        for (ConstructorParameter parameter : parameters) {
            constructorDependencies.add(new ConstructorDependency(
                    parameter.name(), parameter.type(), parameter.parameterProperty()));
            if (parameter.parameterProperty()) {
                members.add(parameterPropertyMember(typeId, parameter));
            }
        }

        Map<String, String> constructorMetadata = new LinkedHashMap<>(memberMetadata("constructor"));
        if (!parameters.isEmpty()) {
            constructorMetadata.put("constructorParameterCount", Integer.toString(parameters.size()));
            constructorMetadata.put("constructorParameterTypes", parameters.stream()
                    .map(ConstructorParameter::type)
                    .filter(value -> !value.isBlank())
                    .distinct()
                    .reduce((left, right) -> left + ";" + right)
                    .orElse(""));
        }
        members.add(new ParsedCodeMember(
                memberId(typeId, "constructor", ownerSimpleName),
                ParsedCodeMemberKind.CONSTRUCTOR,
                ownerSimpleName,
                "",
                signatureFrom(index, end),
                visibility,
                annotationNames,
                Map.copyOf(constructorMetadata),
                null,
                annotationDetails,
                List.copyOf(modifiers),
                null,
                ParsedCodeConfidence.MEDIUM));
        return advanceAfterCallable(index, end);
    }

    private ParsedCodeMember parameterPropertyMember(String typeId, ConstructorParameter parameter) {
        Map<String, String> metadata = new LinkedHashMap<>(memberMetadata("constructor-parameter-property"));
        metadata.put(ParsedCodeMetadataKeys.CONSTRUCTOR_PARAMETER, "true");
        metadata.put(ParsedCodeMetadataKeys.PARAMETER_PROPERTY, "true");
        metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "constructor-parameter-property");
        if (parameter.injectionHint()) {
            metadata.put(ParsedCodeMetadataKeys.INJECTION_HINT, "angular-constructor");
        }
        return new ParsedCodeMember(
                memberId(typeId, "parameter-property", parameter.name()),
                ParsedCodeMemberKind.FIELD,
                parameter.name(),
                parameter.type(),
                propertySignature(parameter.name(), parameter.type()),
                parameter.visibility(),
                parameter.annotations(),
                Map.copyOf(metadata),
                null,
                parameter.annotationDetails(),
                parameter.modifiers(),
                null,
                ParsedCodeConfidence.MEDIUM);
    }


    record Extraction(List<ParsedCodeModule> modules, List<ParsedCodeType> types, List<ParsedCodeRelation> relations) {
    }
}
