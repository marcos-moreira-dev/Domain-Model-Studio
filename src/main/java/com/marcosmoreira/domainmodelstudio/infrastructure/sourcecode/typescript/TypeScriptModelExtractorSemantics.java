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

/** Extracción de miembros, imports, dependencias y metadata semántica TypeScript. */
abstract class TypeScriptModelExtractorSemantics extends TypeScriptModelExtractorState {
    TypeScriptModelExtractorSemantics(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens) {
        super(sourceRoot, file, tokens);
    }

    TypeScriptModelExtractorSemantics(SourceRoot sourceRoot, SourceFileCandidate file, List<TypeScriptToken> tokens, String source) {
        super(sourceRoot, file, tokens, source);
    }

    protected List<ConstructorParameter> constructorParameters(int openParen, int end) {
        int closeParen = findMatching(openParen, "(", ")");
        if (closeParen < 0 || closeParen > end) {
            return List.of();
        }
        List<ConstructorParameter> out = new ArrayList<>();
        int segmentStart = openParen + 1;
        int round = 0;
        int square = 0;
        int curly = 0;
        int angle = 0;
        for (int index = segmentStart; index <= closeParen; index++) {
            String text = index < closeParen ? tokens.get(index).text() : ",";
            if (index < closeParen) {
                switch (text) {
                    case "(" -> round++;
                    case ")" -> round = Math.max(0, round - 1);
                    case "[" -> square++;
                    case "]" -> square = Math.max(0, square - 1);
                    case "{" -> curly++;
                    case "}" -> curly = Math.max(0, curly - 1);
                    case "<" -> angle++;
                    case ">" -> angle = Math.max(0, angle - 1);
                    default -> {
                    }
                }
            }
            if (",".equals(text) && round == 0 && square == 0 && curly == 0 && angle == 0) {
                ConstructorParameter parameter = constructorParameter(segmentStart, index);
                if (parameter != null && !parameter.name().isBlank()) {
                    out.add(parameter);
                }
                segmentStart = index + 1;
            }
        }
        return List.copyOf(out);
    }

    protected ConstructorParameter constructorParameter(int start, int end) {
        int index = start;
        List<TypeScriptDecoratorDescriptor> decorators = new ArrayList<>();
        while (index < end && tokens.get(index).is("@")) {
            TypeScriptDecoratorDescriptor decorator = TypeScriptDecoratorExtractor.read(source, tokens, index);
            if (!decorator.name().isBlank()) {
                decorators.add(decorator);
            }
            index = Math.max(index + 1, decorator.nextTokenIndex());
        }
        ParsedCodeVisibility visibility = ParsedCodeVisibility.PUBLIC;
        List<ParsedCodeModifier> modifiers = new ArrayList<>();
        boolean explicitVisibility = false;
        while (index < end && isMemberModifier(tokens.get(index).text())) {
            String modifier = tokens.get(index).text();
            if (List.of("public", "private", "protected").contains(modifier)) {
                explicitVisibility = true;
            }
            visibility = visibilityFromModifier(modifier, visibility);
            ParsedCodeModifier.fromText(modifier).ifPresent(value -> {
                if (!modifiers.contains(value)) {
                    modifiers.add(value);
                }
            });
            index++;
        }
        if (index >= end || !tokens.get(index).isIdentifier()) {
            return null;
        }
        String name = tokens.get(index).text();
        index++;
        if (index < end && tokens.get(index).is("?")) {
            if (!modifiers.contains(ParsedCodeModifier.OPTIONAL)) {
                modifiers.add(ParsedCodeModifier.OPTIONAL);
            }
            index++;
        }
        if (index >= end || !tokens.get(index).is(":")) {
            return new ConstructorParameter(name, "", visibility, List.copyOf(modifiers),
                    decorators.stream().map(TypeScriptDecoratorDescriptor::annotationName).toList(),
                    decorators.stream().map(TypeScriptDecoratorDescriptor::toAnnotation).toList(),
                    explicitVisibility || modifiers.contains(ParsedCodeModifier.READONLY), hasInjectionDecorator(decorators));
        }
        int typeStart = ++index;
        int equals = end;
        for (int cursor = typeStart; cursor < end; cursor++) {
            if (tokens.get(cursor).is("=")) {
                equals = cursor;
                break;
            }
        }
        String type = renderTokens(typeStart, equals);
        return new ConstructorParameter(name, type, visibility, List.copyOf(modifiers),
                decorators.stream().map(TypeScriptDecoratorDescriptor::annotationName).toList(),
                decorators.stream().map(TypeScriptDecoratorDescriptor::toAnnotation).toList(),
                explicitVisibility || modifiers.contains(ParsedCodeModifier.READONLY), hasInjectionDecorator(decorators));
    }

    protected boolean hasInjectionDecorator(List<TypeScriptDecoratorDescriptor> decorators) {
        return decorators.stream().map(TypeScriptDecoratorDescriptor::simpleName)
                .anyMatch(name -> List.of("Inject", "Optional", "Self", "SkipSelf", "Host").contains(name));
    }

    protected void collectConstructorDependencies(ParsedCodeType type, List<ConstructorDependency> dependencies) {
        for (ConstructorDependency dependency : dependencies == null ? List.<ConstructorDependency>of() : dependencies) {
            for (String target : TypeScriptTypeNamePolicy.associationTargets(dependency.type())) {
                Map<String, String> metadata = new LinkedHashMap<>(relationMetadata(
                        "Dependencia TypeScript detectada desde parámetro de constructor " + dependency.name() + "."));
                metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, dependency.name());
                metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN,
                        dependency.parameterProperty() ? "constructor-parameter-property" : "constructor-parameter");
                metadata.put(ParsedCodeMetadataKeys.INJECTION_HINT, "constructor");
                addRelation(type, target, ParsedCodeRelationKind.DEPENDENCY,
                        "Dependencia TypeScript detectada desde parámetro de constructor " + dependency.name() + ".",
                        Map.copyOf(metadata));
            }
        }
    }

    protected void collectCallableDependencies(ParsedCodeType type, List<ParsedCodeMember> members) {
        for (ParsedCodeMember member : members == null ? List.<ParsedCodeMember>of() : members) {
            if (member.kind() != ParsedCodeMemberKind.METHOD) {
                continue;
            }
            LinkedHashMap<String, Boolean> targets = new LinkedHashMap<>();
            for (String target : TypeScriptTypeNamePolicy.associationTargets(member.type())) {
                targets.put(target, Boolean.TRUE);
            }
            for (String target : TypeScriptTypeNamePolicy.associationTargets(member.signature())) {
                targets.put(target, Boolean.TRUE);
            }
            for (String target : targets.keySet()) {
                Map<String, String> metadata = new LinkedHashMap<>(relationMetadata(
                        "Dependencia TypeScript detectada desde firma de método " + member.name() + "."));
                metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, member.name());
                metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "method-signature");
                addRelation(type, target, ParsedCodeRelationKind.DEPENDENCY,
                        "Dependencia TypeScript detectada desde firma de método " + member.name() + ".",
                        Map.copyOf(metadata));
            }
        }
    }

    protected void collectHeaderRelations(ParsedCodeType type, int start, int end) {
        int index = start;
        while (index < end) {
            String token = tokens.get(index).text();
            if ("extends".equals(token)) {
                index = collectTypeList(type, index + 1, end, ParsedCodeRelationKind.EXTENDS,
                        "Herencia TypeScript detectada desde extends.");
            } else if ("implements".equals(token)) {
                index = collectTypeList(type, index + 1, end, ParsedCodeRelationKind.IMPLEMENTS,
                        "Realización TypeScript detectada desde implements.");
            } else {
                index++;
            }
        }
    }
    protected int collectTypeList(ParsedCodeType type, int start, int end, ParsedCodeRelationKind kind,
                                String description) {
        int index = start;
        int angleDepth = 0;
        boolean expectRootType = true;
        while (index < end) {
            String text = tokens.get(index).text();
            if ("{".equals(text) || "=".equals(text) || ";".equals(text)
                    || "extends".equals(text) || "implements".equals(text)) {
                break;
            }
            if ("<".equals(text)) {
                angleDepth++;
                index++;
                continue;
            }
            if (">".equals(text)) {
                angleDepth = Math.max(0, angleDepth - 1);
                index++;
                continue;
            }
            if (angleDepth == 0 && ",".equals(text)) {
                expectRootType = true;
                index++;
                continue;
            }
            if (angleDepth == 0 && expectRootType && tokens.get(index).isIdentifier()) {
                StringBuilder qualified = new StringBuilder(tokens.get(index).text());
                int cursor = index + 1;
                while (cursor + 1 < end && tokens.get(cursor).is(".") && tokens.get(cursor + 1).isIdentifier()) {
                    qualified.append('.').append(tokens.get(cursor + 1).text());
                    cursor += 2;
                }
                addRelation(type, TypeScriptTypeNamePolicy.simpleName(qualified.toString()), kind, description);
                expectRootType = false;
                index = cursor;
                continue;
            }
            index++;
        }
        return index;
    }
    protected void collectAssociationRelations(ParsedCodeType type, List<ParsedCodeMember> members) {
        for (ParsedCodeMember member : members) {
            if (member.kind() != ParsedCodeMemberKind.FIELD && member.kind() != ParsedCodeMemberKind.PROPERTY) {
                continue;
            }
            for (String target : TypeScriptTypeNamePolicy.associationTargets(member.type())) {
                addRelation(type, target, ParsedCodeRelationKind.ASSOCIATION,
                        "Asociación TypeScript detectada desde miembro tipado " + member.name() + ".",
                        TypeScriptRelationSemanticSupport.fieldMetadata(relationMetadata(
                                "Asociación TypeScript detectada desde miembro tipado " + member.name() + "."),
                                member.name(), member.type()));
            }
        }
    }
    protected void collectAliasAssociations(ParsedCodeType type, int start, int end) {
        StringBuilder expression = new StringBuilder();
        for (int index = start; index < end; index++) {
            expression.append(tokens.get(index).text()).append(' ');
        }
        for (String target : TypeScriptTypeNamePolicy.associationTargets(expression.toString())) {
            addRelation(type, target, ParsedCodeRelationKind.ASSOCIATION,
                    "Asociación TypeScript detectada desde type alias explícito.",
                    TypeScriptRelationSemanticSupport.typeAliasMetadata(relationMetadata(
                            "Asociación TypeScript detectada desde type alias explícito.")));
        }
    }
    protected List<ParsedCodeImport> importsForFile() {
        if (source.isBlank()) {
            return List.of();
        }
        List<ParsedCodeImport> out = new ArrayList<>();
        Pattern pattern = Pattern.compile("(?ms)^\\s*import\\s+(?:type\\s+)?(.+?)\\s+from\\s+['\\\"]([^'\\\"]+)['\\\"]\\s*;?");
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            String clause = matcher.group(1).strip();
            String moduleSpecifier = matcher.group(2).strip();
            String moduleName = moduleNameForImport(moduleSpecifier);
            if (clause.startsWith("{")) {
                addNamedImports(out, clause, moduleName, matcher.group(0));
            } else if (clause.startsWith("*")) {
                addNamespaceImport(out, clause, moduleName, matcher.group(0));
            } else {
                addDefaultAndNamedImports(out, clause, moduleName, matcher.group(0));
            }
        }
        return List.copyOf(out);
    }

    protected void addNamedImports(List<ParsedCodeImport> out, String clause, String moduleName, String rawImport) {
        String body = clause.replaceFirst("^\\{", "").replaceFirst("}.*$", "");
        for (String part : body.split(",")) {
            addNamedImport(out, part, moduleName, rawImport);
        }
    }

    protected void addDefaultAndNamedImports(List<ParsedCodeImport> out, String clause, String moduleName, String rawImport) {
        String[] pieces = clause.split(",", 2);
        String defaultName = pieces[0].strip();
        if (!defaultName.isBlank() && !defaultName.startsWith("{")) {
            out.add(new ParsedCodeImport(rawImport, qualify(moduleName, defaultName), defaultName, false, false, null));
        }
        if (pieces.length > 1 && pieces[1].contains("{")) {
            addNamedImports(out, pieces[1], moduleName, rawImport);
        }
    }

    protected void addNamespaceImport(List<ParsedCodeImport> out, String clause, String moduleName, String rawImport) {
        Matcher matcher = Pattern.compile("\\*\\s+as\\s+([A-Za-z_$][A-Za-z0-9_$]*)").matcher(clause);
        if (matcher.find()) {
            out.add(new ParsedCodeImport(rawImport, moduleName, matcher.group(1), true, false, null));
        }
    }

    protected void addNamedImport(List<ParsedCodeImport> out, String part, String moduleName, String rawImport) {
        String value = part.strip();
        if (value.isBlank()) {
            return;
        }
        String[] aliasParts = value.split("\\s+as\\s+", 2);
        String importedName = aliasParts[0].strip();
        String alias = aliasParts.length > 1 ? aliasParts[1].strip() : "";
        if (!importedName.isBlank()) {
            out.add(new ParsedCodeImport(rawImport, qualify(moduleName, importedName), alias, false, false, null));
        }
    }

    protected String qualify(String moduleName, String importedName) {
        String module = moduleName == null ? "" : moduleName.strip();
        String imported = importedName == null ? "" : importedName.strip();
        if (module.isBlank()) {
            return imported;
        }
        return imported.isBlank() ? module : module + "." + imported;
    }

    protected String moduleNameForImport(String moduleSpecifier) {
        String specifier = moduleSpecifier == null ? "" : moduleSpecifier.strip();
        if (specifier.isBlank()) {
            return "";
        }
        if (!specifier.startsWith(".")) {
            return specifier.replace('/', '.').replaceAll("^@", "");
        }
        Path parent = file.relativePath().getParent();
        Path base = parent == null ? Path.of("") : parent;
        Path resolved = base.resolve(specifier).normalize();
        return stripExtension(resolved.toString()).replace('\\', '.').replace('/', '.');
    }

    protected String stripExtension(String value) {
        return value.replaceAll("\\.(ts|tsx|js|jsx)$", "");
    }

    protected Map<String, String> typeMetadata(String keyword, String simpleName, int bodyStart, int bodyEnd,
                                             TypeScriptTypeSemanticPlugin.Contribution angularSemantics,
                                             boolean abstractType) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, "typescript");
        metadata.put(ParsedCodeMetadataKeys.SOURCE_PATH, file.relativePath().toString());
        metadata.put(ParsedCodeMetadataKeys.ABSOLUTE_SOURCE_PATH, file.absolutePath().toString());
        metadata.put(ParsedCodeMetadataKeys.SOURCE_ROOT_PATH, sourceRoot.path().toString());
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, "typescript-structured-lexical-model-extractor");
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, "MEDIUM");
        metadata.put(ParsedCodeMetadataKeys.DECLARATION_KIND, keyword);
        metadata.put("declaration", keyword);
        metadata.putAll(angularSemantics == null ? Map.of() : angularSemantics.metadata());
        if (abstractType) {
            metadata.put(ParsedCodeMetadataKeys.ABSTRACT_TYPE, "true");
        }
        String apiCalls = TypeScriptApiClientRouteExtractor.apiClientRoutesFor(source, tokens, simpleName, bodyStart, bodyEnd);
        if (!apiCalls.isBlank()) {
            metadata.put(ParsedCodeMetadataKeys.API_CLIENT_ROUTES, apiCalls);
        }
        return Map.copyOf(metadata);
    }

    protected boolean abstractModifierBefore(int declarationStart) {
        int index = declarationStart - 1;
        while (index >= 0) {
            String text = tokens.get(index).text();
            if ("abstract".equals(text)) {
                return true;
            }
            if (!isSkippableModifier(text)) {
                return false;
            }
            index--;
        }
        return false;
    }

}
