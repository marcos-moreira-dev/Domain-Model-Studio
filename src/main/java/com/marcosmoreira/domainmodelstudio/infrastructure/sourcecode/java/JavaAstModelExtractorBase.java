package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationSemanticPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRef;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.lang.model.element.Modifier;

abstract class JavaAstModelExtractorBase extends JavaAstSyntaxSupport {
    protected static final String JAVA = "java";
    protected static final String PARSER_ENGINE = "jdk-javac-ast";

    protected final SourceRoot sourceRoot;
    protected final SourceFileCandidate file;
    protected final CompilationUnitTree unit;
    protected final Map<String, ParsedCodeModule> modulesById = new LinkedHashMap<>();
    protected final List<ParsedCodeType> types = new ArrayList<>();
    protected final List<ParsedCodeRelation> relations = new ArrayList<>();
    protected final Set<String> relationKeys = new LinkedHashSet<>();
    protected final JavaAstSemanticPluginPipeline semanticPlugins;

    JavaAstModelExtractorBase(SourceRoot sourceRoot, SourceFileCandidate file, CompilationUnitTree unit,
                              JavaAstSemanticPluginPipeline semanticPlugins) {
        this.sourceRoot = sourceRoot;
        this.file = file;
        this.unit = unit;
        this.semanticPlugins = semanticPlugins == null
                ? new JavaAstSemanticPluginPipeline(List.of())
                : semanticPlugins;
    }

    protected ParsedCodeModule moduleFor(String packageName) {
        String moduleName = packageName.isBlank() ? moduleNameFromPath() : packageName;
        String id = sourceRoot.id() + ":" + sanitize(moduleName.isBlank() ? "default" : moduleName);
        return modulesById.computeIfAbsent(id, key -> new ParsedCodeModule(key, sourceRoot.id(), moduleName,
                moduleName.isBlank() ? "default" : moduleName, file.relativePath().getParent()));
    }

    protected List<ParsedCodeImport> imports() {
        List<ParsedCodeImport> out = new ArrayList<>();
        for (ImportTree importTree : unit.getImports()) {
            String qualifiedName = importTree.getQualifiedIdentifier() == null
                    ? ""
                    : importTree.getQualifiedIdentifier().toString();
            boolean wildcard = qualifiedName.endsWith(".*");
            String normalizedQualifiedName = wildcard
                    ? qualifiedName.substring(0, Math.max(0, qualifiedName.length() - 2))
                    : qualifiedName;
            out.add(new ParsedCodeImport(importTree.toString(), normalizedQualifiedName, "", wildcard,
                    importTree.isStatic(), null));
        }
        return List.copyOf(out);
    }

    protected String packageName() {
        return unit.getPackageName() == null ? "" : unit.getPackageName().toString();
    }

    protected String moduleNameFromPath() {
        return file.relativePath().getParent() == null ? "" : file.relativePath().getParent().toString().replace('\\', '.').replace('/', '.');
    }

    protected Map<String, String> typeMetadata(ClassTree classTree, int nestingLevel,
                                             List<ParsedCodeAnnotation> annotations,
                                             List<ParsedCodeMember> members,
                                             List<ParsedCodeFrameworkFacet> frameworkFacets) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, JAVA);
        metadata.put(ParsedCodeMetadataKeys.SOURCE_PATH, file.relativePath().toString());
        metadata.put(ParsedCodeMetadataKeys.ABSOLUTE_SOURCE_PATH, file.absolutePath().toString());
        metadata.put(ParsedCodeMetadataKeys.SOURCE_ROOT_PATH, sourceRoot.path().toString());
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, PARSER_ENGINE);
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, ParsedCodeConfidence.HIGH.name());
        metadata.put(ParsedCodeMetadataKeys.DECLARATION_KIND, classTree.getKind().name().toLowerCase(Locale.ROOT));
        metadata.put("nestingLevel", Integer.toString(nestingLevel));
        String frameworkHint = frameworkHint(annotations);
        if (!frameworkHint.isBlank()) {
            metadata.put(ParsedCodeMetadataKeys.FRAMEWORK_HINT, frameworkHint);
        }
        List<String> endpointLabels = semanticPlugins.endpointLabels(annotations, members);
        if (!endpointLabels.isEmpty()) {
            metadata.put(ParsedCodeMetadataKeys.API_ENDPOINTS, String.join(";", endpointLabels));
        }
        semanticPlugins.appendTypeMetadata(annotations, members, metadata);
        if (!frameworkFacets.isEmpty()) {
            metadata.put(ParsedCodeMetadataKeys.FRAMEWORK_FACETS, frameworkFacets.stream()
                    .map(facet -> facet.framework() + ":" + facet.kind())
                    .distinct()
                    .reduce((left, right) -> left + "," + right)
                    .orElse(""));
        }
        if (classTree.getModifiers().getFlags().contains(Modifier.ABSTRACT)) {
            metadata.put(ParsedCodeMetadataKeys.ABSTRACT_TYPE, "true");
        }
        JavaSealedTypeMetadataSupport.append(classTree, metadata);
        return Map.copyOf(metadata);
    }

    protected ParsedCodeTypeKind kindFor(ClassTree classTree) {
        return switch (classTree.getKind()) {
            case INTERFACE, ANNOTATION_TYPE -> ParsedCodeTypeKind.INTERFACE;
            case ENUM -> ParsedCodeTypeKind.ENUM;
            case RECORD -> ParsedCodeTypeKind.RECORD;
            default -> ParsedCodeTypeKind.CLASS;
        };
    }

    protected ParsedCodeVisibility visibility(ModifiersTree modifiers) {
        if (modifiers.getFlags().contains(Modifier.PUBLIC)) {
            return ParsedCodeVisibility.PUBLIC;
        }
        if (modifiers.getFlags().contains(Modifier.PROTECTED)) {
            return ParsedCodeVisibility.PROTECTED;
        }
        if (modifiers.getFlags().contains(Modifier.PRIVATE)) {
            return ParsedCodeVisibility.PRIVATE;
        }
        return ParsedCodeVisibility.PACKAGE_PRIVATE;
    }

    protected List<ParsedCodeAnnotation> annotationsDetailed(ModifiersTree modifiers) {
        List<ParsedCodeAnnotation> details = new ArrayList<>();
        if (modifiers == null) {
            return List.of();
        }
        for (AnnotationTree annotationTree : modifiers.getAnnotations()) {
            details.add(annotationFromRaw(annotationTree.toString()));
        }
        return List.copyOf(details);
    }

    protected ParsedCodeAnnotation annotationFromRaw(String rawText) {
        String raw = rawText == null ? "" : rawText.strip();
        String withoutAt = raw.startsWith("@") ? raw.substring(1) : raw;
        String name = withoutAt;
        Map<String, String> args = new LinkedHashMap<>();
        int paren = withoutAt.indexOf('(');
        if (paren >= 0) {
            name = withoutAt.substring(0, paren).strip();
            String inside = betweenOuterParentheses(withoutAt.substring(paren));
            args.putAll(parseAnnotationArguments(inside));
        }
        return new ParsedCodeAnnotation(name, args, raw, ParsedCodeSourceSpan.none());
    }

    protected List<String> rawAnnotationTexts(List<ParsedCodeAnnotation> details) {
        return details.stream()
                .map(annotation -> annotation.rawText().isBlank() ? "@" + annotation.name() : annotation.rawText())
                .toList();
    }

    protected List<ParsedCodeModifier> modifiers(ModifiersTree modifiers, ParsedCodeVisibility visibility) {
        List<ParsedCodeModifier> out = new ArrayList<>();
        switch (visibility == null ? ParsedCodeVisibility.UNKNOWN : visibility) {
            case PUBLIC -> out.add(ParsedCodeModifier.PUBLIC);
            case PROTECTED -> out.add(ParsedCodeModifier.PROTECTED);
            case PRIVATE -> out.add(ParsedCodeModifier.PRIVATE);
            case PACKAGE_PRIVATE -> out.add(ParsedCodeModifier.PACKAGE_PRIVATE);
            default -> {
            }
        }
        if (modifiers == null) {
            return List.copyOf(out);
        }
        for (Modifier modifier : modifiers.getFlags()) {
            switch (modifier) {
                case STATIC -> addIfMissing(out, ParsedCodeModifier.STATIC);
                case FINAL -> addIfMissing(out, ParsedCodeModifier.FINAL);
                case ABSTRACT -> addIfMissing(out, ParsedCodeModifier.ABSTRACT);
                case SEALED -> addIfMissing(out, ParsedCodeModifier.SEALED);
                default -> {
                }
            }
        }
        return List.copyOf(out);
    }

    protected List<String> stereotypesForType(List<ParsedCodeAnnotation> annotations, ParsedCodeTypeKind kind) {
        List<String> stereotypes = new ArrayList<>();
        if (kind == ParsedCodeTypeKind.RECORD) {
            stereotypes.add("record");
        }
        stereotypes.addAll(semanticPlugins.stereotypes(annotations));
        return stereotypes.stream().distinct().toList();
    }

    protected List<ParsedCodeFrameworkFacet> frameworkFacetsForType(List<ParsedCodeAnnotation> annotations,
                                                                   List<ParsedCodeMember> members,
                                                                   ParsedCodeTypeKind kind) {
        List<ParsedCodeFrameworkFacet> facets = new ArrayList<>();
        facets.addAll(semanticPlugins.facets(annotations, members));
        if (kind == ParsedCodeTypeKind.RECORD) {
            facets.add(new ParsedCodeFrameworkFacet("java", "record", Map.of("componentFields", Long.toString(members.stream()
                    .filter(member -> Boolean.parseBoolean(member.metadata().getOrDefault("recordComponent", "false")))
                    .count())), ParsedCodeSourceSpan.none(), ParsedCodeConfidence.HIGH));
        }
        return List.copyOf(facets);
    }









    protected ParsedCodeMultiplicity multiplicityForField(ParsedCodeMember member) {
        String type = member.type().toLowerCase(Locale.ROOT);
        if (type.contains("list<") || type.contains("set<") || type.contains("collection<") || type.contains("map<")
                || type.endsWith("[]")) {
            return ParsedCodeMultiplicity.many();
        }
        return semanticPlugins.explicitMultiplicity(member).orElseGet(ParsedCodeMultiplicity::unknown);
    }

    protected ParsedCodeConfidence confidenceForRelation(ParsedCodeRelationKind kind) {
        return switch (kind == null ? ParsedCodeRelationKind.UNKNOWN : kind) {
            case EXTENDS, IMPLEMENTS, DEPENDENCY -> ParsedCodeConfidence.HIGH;
            case COMPOSITION, AGGREGATION, ASSOCIATION -> ParsedCodeConfidence.MEDIUM;
            default -> ParsedCodeConfidence.UNKNOWN;
        };
    }

    protected void addRelation(ParsedCodeType source, String targetName, ParsedCodeRelationKind kind, String description,
                             Map<String, String> metadata, ParsedCodeMultiplicity sourceMultiplicity,
                             ParsedCodeMultiplicity targetMultiplicity, ParsedCodeConfidence confidence) {
        if (targetName == null || targetName.isBlank() || targetName.equals(source.simpleName())) {
            return;
        }
        String normalizedTarget = JavaTypeNamePolicy.simpleName(targetName);
        String key = source.id() + "|" + normalizedTarget + "|" + kind.name() + "|"
                + (metadata == null ? "" : metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, ""));
        if (!relationKeys.add(key)) {
            return;
        }
        String id = source.id() + ":" + kind.name().toLowerCase(Locale.ROOT) + ":" + sanitize(normalizedTarget) + ":" + relations.size();
        Map<String, String> finalMetadata = relationMetadata(description, metadata, confidence, kind);
        relations.add(new ParsedCodeRelation(id, source.id(), normalizedTarget, kind, description,
                finalMetadata, ParsedCodeTypeRef.fromRaw(normalizedTarget),
                List.of(new ParsedCodeRelationEvidence(description, finalMetadata.getOrDefault(
                        ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, ""), finalMetadata.getOrDefault(
                        ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, normalizedTarget), ParsedCodeSourceSpan.none(),
                        confidence, finalMetadata)), sourceMultiplicity, targetMultiplicity, ParsedCodeSourceSpan.none(), confidence));
    }

    protected Map<String, String> memberMetadata(String declarationKind, ModifiersTree modifiers,
                                               List<ParsedCodeAnnotation> annotations) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, JAVA);
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, PARSER_ENGINE);
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, ParsedCodeConfidence.HIGH.name());
        metadata.put(ParsedCodeMetadataKeys.DECLARATION_KIND, declarationKind);
        metadata.put(ParsedCodeMetadataKeys.MODIFIERS, modifiers(modifiers, visibility(modifiers)).stream()
                .map(ParsedCodeModifier::id)
                .reduce((left, right) -> left + "," + right)
                .orElse(""));
        if (!annotations.isEmpty()) {
            metadata.put("annotationNames", annotations.stream().map(ParsedCodeAnnotation::name)
                    .reduce((left, right) -> left + "," + right)
                    .orElse(""));
        }
        return metadata;
    }

    protected Map<String, String> syntheticMemberMetadata(String framework, String sourceAnnotation) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, JAVA);
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, PARSER_ENGINE);
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, ParsedCodeConfidence.MEDIUM.name());
        metadata.put(ParsedCodeMetadataKeys.SYNTHETIC, "true");
        metadata.put("generatedBy", framework);
        metadata.put("generatedFromAnnotation", sourceAnnotation);
        metadata.put("displayPolicy", "hide-by-default");
        return metadata;
    }

    protected Map<String, String> relationMetadata(String evidence, Map<String, String> original,
                                                 ParsedCodeConfidence confidence, ParsedCodeRelationKind kind) {
        Map<String, String> metadata = new LinkedHashMap<>(original == null ? Map.of() : original);
        metadata.putIfAbsent(ParsedCodeMetadataKeys.LANGUAGE, JAVA);
        metadata.putIfAbsent(ParsedCodeMetadataKeys.PARSER_ENGINE, PARSER_ENGINE);
        metadata.putIfAbsent(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, ParsedCodeConfidence.HIGH.name());
        metadata.putIfAbsent(ParsedCodeMetadataKeys.RELATION_CONFIDENCE,
                (confidence == null ? ParsedCodeConfidence.UNKNOWN : confidence).name());
        metadata.putIfAbsent(ParsedCodeMetadataKeys.RELATION_EVIDENCE, evidence == null ? "" : evidence);
        if (!metadata.containsKey(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS)) {
            metadata = new LinkedHashMap<>(com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic
                    .SourceCodeRelationInferencePolicy.apply(metadata,
                            JavaRelationSemanticSupport.assertionFor(metadata, kind, evidence)));
        }
        return Map.copyOf(metadata);
    }


    protected String frameworkHint(List<ParsedCodeAnnotation> annotations) {
        return semanticPlugins.frameworkHint(annotations);
    }

    protected void addIfMissing(List<String> values, String value) {
        if (!values.contains(value)) {
            values.add(value);
        }
    }

    protected <T> void addIfMissing(List<T> values, T value) {
        if (!values.contains(value)) {
            values.add(value);
        }
    }




    protected String typeId(String qualifiedName) {
        return sourceRoot.id() + ":" + qualifiedName;
    }

    protected String memberId(String ownerQualifiedName, String kind, String name) {
        return typeId(ownerQualifiedName) + ":" + kind + ":" + name;
    }

    protected static String sanitize(String value) {
        return value == null ? "default" : value.strip().replaceAll("[^A-Za-z0-9_.-]+", "-");
    }

}
