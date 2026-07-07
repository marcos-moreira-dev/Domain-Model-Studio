package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Relación normalizada entre tipos o nombres de tipo detectados en código fuente. */
public record ParsedCodeRelation(
        String id,
        String sourceTypeId,
        String targetTypeName,
        ParsedCodeRelationKind kind,
        String description,
        Map<String, String> metadata,
        ParsedCodeTypeRef targetTypeRef,
        List<ParsedCodeRelationEvidence> evidence,
        ParsedCodeMultiplicity sourceMultiplicity,
        ParsedCodeMultiplicity targetMultiplicity,
        ParsedCodeSourceSpan sourceSpan,
        ParsedCodeConfidence confidence
) {
    public ParsedCodeRelation {
        id = required(id, "id");
        sourceTypeId = required(sourceTypeId, "sourceTypeId");
        targetTypeName = required(targetTypeName, "targetTypeName");
        kind = kind == null ? ParsedCodeRelationKind.UNKNOWN : kind;
        description = normalize(description);
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        targetTypeRef = targetTypeRef == null ? ParsedCodeTypeRef.fromRaw(targetTypeName) : targetTypeRef;
        evidence = List.copyOf(evidence == null ? evidenceFromMetadata(metadata) : evidence);
        sourceMultiplicity = sourceMultiplicity == null ? ParsedCodeMultiplicity.unknown() : sourceMultiplicity;
        targetMultiplicity = targetMultiplicity == null ? ParsedCodeMultiplicity.unknown() : targetMultiplicity;
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
        confidence = confidence == null ? confidenceFromMetadata(metadata) : confidence;
    }

    /** Constructor V1 preservado para parsers y políticas existentes. */
    public ParsedCodeRelation(String id,
                              String sourceTypeId,
                              String targetTypeName,
                              ParsedCodeRelationKind kind,
                              String description,
                              Map<String, String> metadata) {
        this(id, sourceTypeId, targetTypeName, kind, description, metadata, ParsedCodeTypeRef.fromRaw(targetTypeName),
                evidenceFromMetadata(metadata), ParsedCodeMultiplicity.unknown(), ParsedCodeMultiplicity.unknown(),
                ParsedCodeSourceSpan.none(), confidenceFromMetadata(metadata));
    }

    public boolean isResolved() {
        return Boolean.parseBoolean(metadata.getOrDefault(ParsedCodeMetadataKeys.RESOLVED, "false"));
    }

    public boolean isInferred() {
        return Boolean.parseBoolean(metadata.getOrDefault(ParsedCodeMetadataKeys.INFERRED, "false"));
    }

    public boolean hasEvidence() {
        return !evidence.isEmpty() || metadata.containsKey(ParsedCodeMetadataKeys.RELATION_EVIDENCE);
    }

    public Optional<String> metadataValue(String key) {
        String normalized = normalize(key);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(metadata.get(normalized)).filter(value -> !value.isBlank());
    }

    private static List<ParsedCodeRelationEvidence> evidenceFromMetadata(Map<String, String> metadata) {
        if (metadata == null) {
            return List.of();
        }
        String reason = metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_EVIDENCE,
                metadata.getOrDefault(ParsedCodeMetadataKeys.INFERENCE_REASON, ""));
        if (reason.isBlank()) {
            return List.of();
        }
        return List.of(ParsedCodeRelationEvidence.of(reason, confidenceFromMetadata(metadata)));
    }

    private static ParsedCodeConfidence confidenceFromMetadata(Map<String, String> metadata) {
        if (metadata == null) {
            return ParsedCodeConfidence.UNKNOWN;
        }
        String explicit = metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_CONFIDENCE,
                metadata.get(ParsedCodeMetadataKeys.PARSER_CONFIDENCE));
        return ParsedCodeConfidence.fromText(explicit);
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " de la relación parseada no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
