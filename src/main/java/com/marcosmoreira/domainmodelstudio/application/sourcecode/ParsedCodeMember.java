package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Miembro normalizado de una clase o interfaz de código fuente. */
public record ParsedCodeMember(
        String id,
        ParsedCodeMemberKind kind,
        String name,
        String type,
        String signature,
        ParsedCodeVisibility visibility,
        List<String> annotations,
        Map<String, String> metadata,
        ParsedCodeTypeRef typeRef,
        List<ParsedCodeAnnotation> annotationDetails,
        List<ParsedCodeModifier> modifiers,
        ParsedCodeSourceSpan sourceSpan,
        ParsedCodeConfidence confidence
) {
    public ParsedCodeMember {
        id = required(id, "id");
        kind = kind == null ? ParsedCodeMemberKind.UNKNOWN : kind;
        name = normalizeOrDefault(name, id);
        type = normalize(type);
        signature = normalize(signature);
        visibility = visibility == null ? ParsedCodeVisibility.UNKNOWN : visibility;
        List<ParsedCodeAnnotation> normalizedAnnotationDetails = List.copyOf(
                annotationDetails == null ? ParsedCodeAnnotation.fromRawNames(annotations) : annotationDetails);
        annotations = List.copyOf(annotations == null || annotations.isEmpty()
                ? normalizedAnnotationDetails.stream().map(ParsedCodeAnnotation::name).filter(value -> !value.isBlank()).toList()
                : annotations.stream().map(ParsedCodeMember::normalize).filter(value -> !value.isBlank()).toList());
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        typeRef = typeRef == null ? ParsedCodeTypeRef.fromRaw(type) : typeRef;
        annotationDetails = normalizedAnnotationDetails;
        modifiers = List.copyOf(modifiers == null ? List.of() : modifiers);
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
        confidence = confidence == null ? confidenceFromMetadata(metadata) : confidence;
    }

    /** Constructor V1 preservado para parsers existentes. */
    public ParsedCodeMember(String id,
                            ParsedCodeMemberKind kind,
                            String name,
                            String type,
                            String signature,
                            ParsedCodeVisibility visibility,
                            List<String> annotations,
                            Map<String, String> metadata) {
        this(id, kind, name, type, signature, visibility, annotations, metadata, ParsedCodeTypeRef.fromRaw(type),
                ParsedCodeAnnotation.fromRawNames(annotations), List.of(), ParsedCodeSourceSpan.none(),
                confidenceFromMetadata(metadata));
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

    public boolean isSynthetic() {
        return Boolean.parseBoolean(metadata.getOrDefault(ParsedCodeMetadataKeys.SYNTHETIC, "false"))
                || hasModifier(ParsedCodeModifier.SYNTHETIC)
                || hasModifier(ParsedCodeModifier.GENERATED);
    }

    public Optional<String> metadataValue(String key) {
        String normalized = normalize(key);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(metadata.get(normalized)).filter(value -> !value.isBlank());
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
            throw new IllegalArgumentException("El " + label + " del miembro parseado no puede estar vacío.");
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
