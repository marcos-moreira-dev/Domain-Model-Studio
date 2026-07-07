package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Resultado auditable producido por el resolvedor neutral de tipos. */
public record ParsedCodeTypeResolution(
        String sourceTypeId,
        String requestedName,
        ParsedCodeTypeRef requestedTypeRef,
        ParsedCodeTypeResolutionStatus status,
        ParsedCodeType target,
        List<ParsedCodeType> candidates,
        String strategy,
        String reason
) {
    public ParsedCodeTypeResolution {
        sourceTypeId = normalize(sourceTypeId);
        requestedName = normalize(requestedName);
        requestedTypeRef = requestedTypeRef == null ? ParsedCodeTypeRef.fromRaw(requestedName) : requestedTypeRef;
        status = status == null ? ParsedCodeTypeResolutionStatus.UNRESOLVED : status;
        candidates = List.copyOf(candidates == null ? List.of() : candidates);
        strategy = normalize(strategy);
        reason = normalize(reason);
    }

    public static ParsedCodeTypeResolution resolved(String sourceTypeId, String requestedName,
                                                    ParsedCodeTypeRef requestedTypeRef, ParsedCodeType target,
                                                    String strategy, String reason) {
        return new ParsedCodeTypeResolution(sourceTypeId, requestedName, requestedTypeRef,
                ParsedCodeTypeResolutionStatus.RESOLVED, target, target == null ? List.of() : List.of(target),
                strategy, reason);
    }

    public static ParsedCodeTypeResolution ambiguous(String sourceTypeId, String requestedName,
                                                     ParsedCodeTypeRef requestedTypeRef, List<ParsedCodeType> candidates,
                                                     String strategy, String reason) {
        return new ParsedCodeTypeResolution(sourceTypeId, requestedName, requestedTypeRef,
                ParsedCodeTypeResolutionStatus.AMBIGUOUS, null, candidates, strategy, reason);
    }

    public static ParsedCodeTypeResolution unresolved(String sourceTypeId, String requestedName,
                                                      ParsedCodeTypeRef requestedTypeRef, String strategy, String reason) {
        return new ParsedCodeTypeResolution(sourceTypeId, requestedName, requestedTypeRef,
                ParsedCodeTypeResolutionStatus.UNRESOLVED, null, List.of(), strategy, reason);
    }

    public static ParsedCodeTypeResolution external(String sourceTypeId, String requestedName,
                                                    ParsedCodeTypeRef requestedTypeRef, String strategy, String reason) {
        return new ParsedCodeTypeResolution(sourceTypeId, requestedName, requestedTypeRef,
                ParsedCodeTypeResolutionStatus.EXTERNAL, null, List.of(), strategy, reason);
    }

    public boolean isResolved() {
        return status == ParsedCodeTypeResolutionStatus.RESOLVED && target != null;
    }

    public boolean isAmbiguous() {
        return status == ParsedCodeTypeResolutionStatus.AMBIGUOUS;
    }

    public Optional<ParsedCodeType> targetOptional() {
        return Optional.ofNullable(target);
    }

    public Map<String, String> applyToMetadata(Map<String, String> original) {
        Map<String, String> metadata = new LinkedHashMap<>(original == null ? Map.of() : original);
        metadata.put(ParsedCodeMetadataKeys.RESOLVED, Boolean.toString(isResolved()));
        metadata.put(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STATUS, status.id());
        metadata.put(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY, strategy);
        metadata.put(ParsedCodeMetadataKeys.TYPE_RESOLUTION_REASON, reason);
        metadata.put(ParsedCodeMetadataKeys.TYPE_RESOLUTION_REQUESTED_NAME, requestedName);
        metadata.put(ParsedCodeMetadataKeys.TYPE_REF_RAW, requestedTypeRef.rawText());
        metadata.put(ParsedCodeMetadataKeys.TYPE_REF_SIMPLE_NAME, requestedTypeRef.simpleName());
        metadata.put(ParsedCodeMetadataKeys.TYPE_REF_QUALIFIED_NAME, requestedTypeRef.qualifiedName());
        if (!candidates.isEmpty()) {
            metadata.put(ParsedCodeMetadataKeys.TYPE_RESOLUTION_CANDIDATES, candidateList(candidates));
        }
        if (isResolved()) {
            metadata.put(ParsedCodeMetadataKeys.TARGET_TYPE_ID, target.id());
            metadata.put(ParsedCodeMetadataKeys.TARGET_QUALIFIED_NAME, target.qualifiedName());
            metadata.put(ParsedCodeMetadataKeys.TARGET_SOURCE_ROOT_ID, target.sourceRootId());
        }
        return Map.copyOf(metadata);
    }

    private static String candidateList(List<ParsedCodeType> candidates) {
        return String.join(",", candidates.stream()
                .map(ParsedCodeType::qualifiedName)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
