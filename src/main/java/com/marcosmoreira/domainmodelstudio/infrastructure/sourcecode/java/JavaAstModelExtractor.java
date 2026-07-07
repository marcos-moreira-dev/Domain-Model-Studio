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

/** Extrae un modelo neutral desde el AST Java ofrecido por el JDK. */
final class JavaAstModelExtractor extends JavaAstModelExtractorBase {
    JavaAstModelExtractor(SourceRoot sourceRoot, SourceFileCandidate file, CompilationUnitTree unit,
                          JavaAstSemanticPluginPipeline semanticPlugins) {
        super(sourceRoot, file, unit, semanticPlugins);
    }

    Extraction extract() {
        String packageName = packageName();
        List<ParsedCodeImport> imports = imports();
        for (Tree declaration : unit.getTypeDecls()) {
            if (declaration instanceof ClassTree classTree) {
                extractType(classTree, packageName, "", 0, imports);
            }
        }
        return new Extraction(List.copyOf(modulesById.values()), List.copyOf(types), List.copyOf(relations));
    }

    private void extractType(ClassTree classTree, String packageName, String outerQualifiedName, int nestingLevel,
                             List<ParsedCodeImport> imports) {
        String simpleName = classTree.getSimpleName().toString();
        if (simpleName.isBlank()) {
            return;
        }
        String qualifiedName = qualifiedName(packageName, outerQualifiedName, simpleName);
        String moduleId = moduleFor(packageName).id();
        ParsedCodeTypeKind kind = kindFor(classTree);
        List<ParsedCodeMember> members = membersFor(classTree, qualifiedName, kind);
        List<ParsedCodeAnnotation> annotationDetails = annotationsDetailed(classTree.getModifiers());
        List<String> annotations = rawAnnotationTexts(annotationDetails);
        List<ParsedCodeModifier> modifiers = modifiers(classTree.getModifiers(), visibility(classTree.getModifiers()));
        List<String> stereotypes = stereotypesForType(annotationDetails, kind);
        List<ParsedCodeFrameworkFacet> frameworkFacets = frameworkFacetsForType(annotationDetails, members, kind);
        ParsedCodeType parsedType = new ParsedCodeType(typeId(qualifiedName), sourceRoot.id(), moduleId, qualifiedName,
                simpleName, kind, file.relativePath(), packageName, members, annotations,
                typeMetadata(classTree, nestingLevel, annotationDetails, members, frameworkFacets), imports,
                annotationDetails, modifiers, stereotypes, frameworkFacets, ParsedCodeSourceSpan.none(), ParsedCodeConfidence.HIGH);
        types.add(parsedType);
        collectInheritanceRelations(parsedType, classTree);
        collectAssociationRelations(parsedType, members);
        collectExecutableDependencyRelations(parsedType, members);
        for (Tree member : classTree.getMembers()) {
            if (member instanceof ClassTree nestedType) {
                extractType(nestedType, packageName, qualifiedName, nestingLevel + 1, imports);
            }
        }
    }

    private List<ParsedCodeMember> membersFor(ClassTree classTree, String ownerQualifiedName, ParsedCodeTypeKind ownerKind) {
        List<ParsedCodeMember> members = new ArrayList<>();
        boolean ownerIsRecord = ownerKind == ParsedCodeTypeKind.RECORD;
        String ownerSimpleName = classTree.getSimpleName().toString();
        for (Tree member : classTree.getMembers()) {
            if (member instanceof VariableTree variableTree) {
                members.add(fieldMember(variableTree, ownerQualifiedName, ownerIsRecord));
            } else if (member instanceof MethodTree methodTree) {
                members.add(methodMember(methodTree, ownerQualifiedName, ownerSimpleName));
            }
        }
        members.addAll(semanticPlugins.syntheticMembers(annotationsDetailed(classTree.getModifiers()),
                ownerQualifiedName, ownerSimpleName, members));
        return List.copyOf(members);
    }

    private ParsedCodeMember fieldMember(VariableTree tree, String ownerQualifiedName, boolean ownerIsRecord) {
        String name = tree.getName().toString();
        String type = tree.getType() == null ? "" : tree.getType().toString();
        List<ParsedCodeAnnotation> annotationDetails = annotationsDetailed(tree.getModifiers());
        Map<String, String> metadata = memberMetadata("field", tree.getModifiers(), annotationDetails);
        if (ownerIsRecord && !tree.getModifiers().getFlags().contains(Modifier.STATIC)) {
            metadata = with(metadata, "recordComponent", "true");
        }
        semanticPlugins.enrichFieldMetadata(annotationDetails, metadata);
        return new ParsedCodeMember(memberId(ownerQualifiedName, "field", name), ParsedCodeMemberKind.FIELD,
                name, type, fieldSignature(name, type), visibility(tree.getModifiers()), rawAnnotationTexts(annotationDetails),
                metadata, ParsedCodeTypeRef.fromRaw(type), annotationDetails,
                modifiers(tree.getModifiers(), visibility(tree.getModifiers())), ParsedCodeSourceSpan.none(), ParsedCodeConfidence.HIGH);
    }

    private ParsedCodeMember methodMember(MethodTree tree, String ownerQualifiedName, String ownerSimpleName) {
        String rawName = tree.getName().toString();
        boolean constructor = rawName.equals("<init>");
        String displayName = constructor ? ownerSimpleName : rawName;
        String returnType = constructor || tree.getReturnType() == null ? "" : tree.getReturnType().toString();
        List<ParsedCodeAnnotation> annotationDetails = annotationsDetailed(tree.getModifiers());
        Map<String, String> metadata = memberMetadata(constructor ? "constructor" : "method", tree.getModifiers(), annotationDetails);
        metadata.put("parameterTypes", parameterTypes(tree));
        metadata.put("parameterNames", parameterNames(tree));
        if (!returnType.isBlank()) {
            metadata.put("returnType", returnType);
        }
        semanticPlugins.enrichMethodMetadata(annotationDetails, metadata);
        return new ParsedCodeMember(memberId(ownerQualifiedName, constructor ? "constructor" : "method", displayName),
                constructor ? ParsedCodeMemberKind.CONSTRUCTOR : ParsedCodeMemberKind.METHOD, displayName, returnType,
                methodSignature(displayName, tree), visibility(tree.getModifiers()), rawAnnotationTexts(annotationDetails),
                metadata, ParsedCodeTypeRef.fromRaw(returnType), annotationDetails,
                modifiers(tree.getModifiers(), visibility(tree.getModifiers())), ParsedCodeSourceSpan.none(), ParsedCodeConfidence.HIGH);
    }



    private void collectInheritanceRelations(ParsedCodeType parsedType, ClassTree classTree) {
        Tree extendsClause = classTree.getExtendsClause();
        if (extendsClause != null) {
            addRelation(parsedType, JavaTypeNamePolicy.simpleName(extendsClause.toString()), ParsedCodeRelationKind.EXTENDS,
                    "Herencia Java detectada desde extends.", Map.of(), ParsedCodeMultiplicity.unknown(),
                    ParsedCodeMultiplicity.one(), ParsedCodeConfidence.HIGH);
        }
        ParsedCodeRelationKind relationKind = parsedType.kind() == ParsedCodeTypeKind.INTERFACE
                ? ParsedCodeRelationKind.EXTENDS
                : ParsedCodeRelationKind.IMPLEMENTS;
        for (Tree implemented : classTree.getImplementsClause()) {
            addRelation(parsedType, JavaTypeNamePolicy.simpleName(implemented.toString()), relationKind,
                    relationKind == ParsedCodeRelationKind.IMPLEMENTS
                            ? "Realización Java detectada desde implements."
                            : "Herencia de interfaz Java detectada.",
                    Map.of(), ParsedCodeMultiplicity.unknown(), ParsedCodeMultiplicity.one(), ParsedCodeConfidence.HIGH);
        }
    }

    private void collectAssociationRelations(ParsedCodeType parsedType, List<ParsedCodeMember> members) {
        for (ParsedCodeMember member : members) {
            if (member.kind() != ParsedCodeMemberKind.FIELD || member.isSynthetic()) {
                continue;
            }
            ParsedCodeRelationKind kind = ParsedCodeRelationSemanticPolicy.kindForField(
                    member.name(), member.type(), member.annotations());
            Map<String, String> metadata = new LinkedHashMap<>(ParsedCodeRelationSemanticPolicy.metadataForField(
                    member.name(), member.type(), member.annotations(), JAVA));
            semanticPlugins.enrichFieldMetadata(member.annotationDetails(), metadata);
            for (String target : JavaTypeNamePolicy.associationTargets(member.type())) {
                addRelation(parsedType, target, kind,
                        ParsedCodeRelationSemanticPolicy.descriptionForField(member.name(), kind), metadata,
                        ParsedCodeMultiplicity.one(), multiplicityForField(member), confidenceForRelation(kind));
            }
        }
    }

    private void collectExecutableDependencyRelations(ParsedCodeType parsedType, List<ParsedCodeMember> members) {
        for (ParsedCodeMember member : members) {
            if (member.kind() != ParsedCodeMemberKind.METHOD && member.kind() != ParsedCodeMemberKind.CONSTRUCTOR) {
                continue;
            }
            for (String type : splitCsv(member.metadata().getOrDefault("parameterTypes", ""))) {
                addExecutableDependency(parsedType, member, type, "Parámetro Java detectado en " + member.name() + ".");
            }
            if (member.kind() == ParsedCodeMemberKind.METHOD && !member.type().isBlank()) {
                addExecutableDependency(parsedType, member, member.type(), "Tipo de retorno Java detectado en " + member.name() + ".");
            }
        }
    }

    private void addExecutableDependency(ParsedCodeType parsedType, ParsedCodeMember member, String typeExpression,
                                         String description) {
        for (String target : JavaTypeNamePolicy.associationTargets(typeExpression)) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ParsedCodeMetadataKeys.LANGUAGE, JAVA);
            metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, member.name());
            metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, typeExpression);
            metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN,
                    member.kind() == ParsedCodeMemberKind.CONSTRUCTOR ? "constructor-parameter" : "method-signature");
            metadata.put(ParsedCodeMetadataKeys.RELATION_OWNERSHIP_HINT, "runtime-use");
            addRelation(parsedType, target, ParsedCodeRelationKind.DEPENDENCY, description, metadata,
                    ParsedCodeMultiplicity.unknown(), ParsedCodeMultiplicity.unknown(), ParsedCodeConfidence.MEDIUM);
        }
    }


    record Extraction(List<ParsedCodeModule> modules, List<ParsedCodeType> types, List<ParsedCodeRelation> relations) {
    }
}
