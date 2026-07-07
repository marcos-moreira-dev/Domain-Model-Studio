package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Tipo normalizado de código fuente listo para convertirse a UML Clases. */
public record ParsedCodeType(
        String id,
        String sourceRootId,
        String moduleId,
        String qualifiedName,
        String simpleName,
        ParsedCodeTypeKind kind,
        Path sourcePath,
        String packageName,
        List<ParsedCodeMember> members,
        List<String> annotations,
        Map<String, String> metadata,
        List<ParsedCodeImport> imports,
        List<ParsedCodeAnnotation> annotationDetails,
        List<ParsedCodeModifier> modifiers,
        List<String> stereotypes,
        List<ParsedCodeFrameworkFacet> frameworkFacets,
        ParsedCodeSourceSpan sourceSpan,
        ParsedCodeConfidence confidence
) {
    public ParsedCodeType {
        id = required(id, "id");
        sourceRootId = required(sourceRootId, "sourceRootId");
        moduleId = normalize(moduleId);
        qualifiedName = normalizeOrDefault(qualifiedName, id);
        simpleName = normalizeOrDefault(simpleName, qualifiedName);
        kind = kind == null ? ParsedCodeTypeKind.UNKNOWN : kind;
        packageName = normalize(packageName);
        members = List.copyOf(members == null ? List.of() : members);
        List<ParsedCodeAnnotation> normalizedAnnotationDetails = List.copyOf(
                annotationDetails == null ? ParsedCodeAnnotation.fromRawNames(annotations) : annotationDetails);
        annotations = List.copyOf(annotations == null || annotations.isEmpty()
                ? normalizedAnnotationDetails.stream().map(ParsedCodeAnnotation::name).filter(name -> !name.isBlank()).toList()
                : annotations.stream().map(ParsedCodeType::normalize).filter(value -> !value.isBlank()).toList());
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        imports = List.copyOf(imports == null ? List.of() : imports);
        annotationDetails = normalizedAnnotationDetails;
        modifiers = List.copyOf(modifiers == null ? List.of() : modifiers);
        stereotypes = List.copyOf(stereotypes == null ? List.of() : stereotypes.stream()
                .map(ParsedCodeType::normalize)
                .filter(value -> !value.isBlank())
                .toList());
        frameworkFacets = List.copyOf(frameworkFacets == null ? List.of() : frameworkFacets);
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
        confidence = confidence == null ? confidenceFromMetadata(metadata) : confidence;
    }

    /** Constructor V1 preservado para no romper parsers y tests existentes. */
    public ParsedCodeType(String id,
                          String sourceRootId,
                          String moduleId,
                          String qualifiedName,
                          String simpleName,
                          ParsedCodeTypeKind kind,
                          Path sourcePath,
                          String packageName,
                          List<ParsedCodeMember> members,
                          List<String> annotations,
                          Map<String, String> metadata) {
        this(id, sourceRootId, moduleId, qualifiedName, simpleName, kind, sourcePath, packageName, members,
                annotations, metadata, List.of(), ParsedCodeAnnotation.fromRawNames(annotations), List.of(), List.of(),
                List.of(), ParsedCodeSourceSpan.none(), confidenceFromMetadata(metadata));
    }

    public String displayName(int maxLength) {
        if (maxLength < 4 || simpleName.length() <= maxLength) {
            return simpleName;
        }
        return simpleName.substring(0, Math.max(1, maxLength - 2)) + "...";
    }

    public boolean hasAnnotation(String annotationName) {
        String normalized = normalize(annotationName);
        if (normalized.isBlank()) {
            return false;
        }
        return annotationDetails.stream().anyMatch(annotation -> annotation.matches(normalized))
                || annotations.stream().anyMatch(annotation -> annotation.equals(normalized)
                || annotation.endsWith("." + normalized) || annotation.contains(normalized));
    }

    public boolean hasModifier(ParsedCodeModifier modifier) {
        return modifier != null && modifiers.contains(modifier);
    }

    public boolean hasStereotype(String stereotype) {
        String normalized = normalize(stereotype);
        return !normalized.isBlank() && stereotypes.stream().anyMatch(value -> value.equalsIgnoreCase(normalized));
    }

    public boolean hasFrameworkFacet(String framework, String facetKind) {
        return frameworkFacets.stream().anyMatch(facet -> facet.matches(framework, facetKind));
    }

    public Optional<String> metadataValue(String key) {
        String normalized = normalize(key);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(metadata.get(normalized)).filter(value -> !value.isBlank());
    }

    public boolean isSynthetic() {
        return Boolean.parseBoolean(metadata.getOrDefault(ParsedCodeMetadataKeys.SYNTHETIC, "false"))
                || hasModifier(ParsedCodeModifier.SYNTHETIC)
                || hasModifier(ParsedCodeModifier.GENERATED);
    }

    private static ParsedCodeConfidence confidenceFromMetadata(Map<String, String> metadata) {
        if (metadata == null) {
            return ParsedCodeConfidence.UNKNOWN;
        }
        return ParsedCodeConfidence.fromText(metadata.get(ParsedCodeMetadataKeys.PARSER_CONFIDENCE));
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " del tipo parseado no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? fallback : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
