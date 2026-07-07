package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRef;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Materializa solo la semántica estructural Lombok que DMS declara de forma explícita. */
final class JavaLombokSemanticEnricher {
    private static final String JAVA = "java";
    private static final String PARSER_ENGINE = "jdk-javac-ast";

    List<ParsedCodeMember> syntheticMembers(List<ParsedCodeAnnotation> annotations, String ownerQualifiedName,
                                            String ownerSimpleName, List<ParsedCodeMember> realMembers) {
        if (annotations == null || annotations.isEmpty()) {
            return List.of();
        }
        List<ParsedCodeMember> out = new ArrayList<>();
        if (JavaAnnotationSupport.has(annotations, "NoArgsConstructor")) {
            out.add(constructor(ownerQualifiedName, ownerSimpleName, "NoArgsConstructor", ""));
        }
        if (JavaAnnotationSupport.has(annotations, "AllArgsConstructor")) {
            out.add(constructor(ownerQualifiedName, ownerSimpleName, "AllArgsConstructor",
                    fieldParameterSignature(realMembers, false)));
        }
        if (JavaAnnotationSupport.has(annotations, "RequiredArgsConstructor")) {
            out.add(constructor(ownerQualifiedName, ownerSimpleName, "RequiredArgsConstructor",
                    fieldParameterSignature(realMembers, true)));
        }
        if (JavaAnnotationSupport.has(annotations, "Builder")) {
            Map<String, String> metadata = syntheticMetadata("Builder");
            metadata.put("lombokGeneratedKind", "builder-factory");
            out.add(new ParsedCodeMember(memberId(ownerQualifiedName, "method", "builder"), ParsedCodeMemberKind.METHOD,
                    "builder", ownerSimpleName + "Builder", "builder()", ParsedCodeVisibility.PUBLIC,
                    List.of("@lombok.Builder"), metadata, ParsedCodeTypeRef.fromRaw(ownerSimpleName + "Builder"),
                    List.of(new ParsedCodeAnnotation("lombok.Builder", Map.of(), "@lombok.Builder", ParsedCodeSourceSpan.none())),
                    List.of(ParsedCodeModifier.STATIC, ParsedCodeModifier.SYNTHETIC, ParsedCodeModifier.GENERATED),
                    ParsedCodeSourceSpan.none(), ParsedCodeConfidence.MEDIUM));
        }
        return List.copyOf(out);
    }

    List<String> stereotypes(List<ParsedCodeAnnotation> annotations) {
        return profile(annotations).isPresent() ? List.of("lombok") : List.of();
    }

    List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> annotations, List<ParsedCodeMember> members) {
        return profile(annotations)
                .map(value -> List.of(new ParsedCodeFrameworkFacet("lombok", value,
                        Map.of("syntheticPolicy", "hide-by-default",
                                "generatedMembers", Long.toString(members.stream().filter(ParsedCodeMember::isSynthetic).count()),
                                ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "ANNOTATION",
                                ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED",
                                ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "lombok-generated-members",
                                ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.LOMBOK_GENERATED_MEMBERS,
                                ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1),
                        ParsedCodeSourceSpan.none(), ParsedCodeConfidence.MEDIUM)))
                .orElseGet(List::of);
    }

    Optional<String> profile(List<ParsedCodeAnnotation> annotations) {
        if (JavaAnnotationSupport.has(annotations, "Value")) {
            return Optional.of("immutable-value");
        }
        if (JavaAnnotationSupport.has(annotations, "Data")) {
            return Optional.of("data-accessors");
        }
        if (JavaAnnotationSupport.has(annotations, "Builder")) {
            return Optional.of("builder");
        }
        if (JavaAnnotationSupport.hasAny(annotations, "Getter", "Setter", "RequiredArgsConstructor",
                "AllArgsConstructor", "NoArgsConstructor")) {
            return Optional.of("generated-boilerplate");
        }
        return Optional.empty();
    }

    boolean detected(List<ParsedCodeAnnotation> annotations) {
        return profile(annotations).isPresent();
    }

    private ParsedCodeMember constructor(String ownerQualifiedName, String ownerSimpleName,
                                         String sourceAnnotation, String params) {
        Map<String, String> metadata = syntheticMetadata(sourceAnnotation);
        metadata.put("lombokGeneratedKind", "constructor");
        metadata.put("parameterTypes", parameterTypes(params));
        return new ParsedCodeMember(memberId(ownerQualifiedName, "constructor", ownerSimpleName + "$" + sourceAnnotation),
                ParsedCodeMemberKind.CONSTRUCTOR, ownerSimpleName, "", ownerSimpleName + "(" + params + ")",
                ParsedCodeVisibility.PUBLIC, List.of("@lombok." + sourceAnnotation), metadata, ParsedCodeTypeRef.unknown(),
                List.of(new ParsedCodeAnnotation("lombok." + sourceAnnotation, Map.of(), "@lombok." + sourceAnnotation,
                        ParsedCodeSourceSpan.none())),
                List.of(ParsedCodeModifier.SYNTHETIC, ParsedCodeModifier.GENERATED), ParsedCodeSourceSpan.none(),
                ParsedCodeConfidence.MEDIUM);
    }

    private Map<String, String> syntheticMetadata(String sourceAnnotation) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, JAVA);
        metadata.put(ParsedCodeMetadataKeys.PARSER_ENGINE, PARSER_ENGINE);
        metadata.put(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, ParsedCodeConfidence.MEDIUM.name());
        metadata.put(ParsedCodeMetadataKeys.SYNTHETIC, "true");
        metadata.put("generatedBy", "lombok");
        metadata.put("generatedFromAnnotation", sourceAnnotation);
        metadata.put("displayPolicy", "hide-by-default");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.LOMBOK_GENERATED_MEMBERS);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
        return metadata;
    }

    private String fieldParameterSignature(List<ParsedCodeMember> members, boolean onlyRequired) {
        return members.stream()
                .filter(member -> member.kind() == ParsedCodeMemberKind.FIELD)
                .filter(member -> !onlyRequired || member.hasModifier(ParsedCodeModifier.FINAL) || member.hasAnnotation("NonNull"))
                .map(member -> member.type() + " " + member.name())
                .reduce((left, right) -> left + ", " + right)
                .orElse("");
    }

    private String parameterTypes(String signature) {
        if (signature == null || signature.isBlank()) {
            return "";
        }
        return splitTopLevel(signature).stream()
                .map(part -> {
                    int space = part.lastIndexOf(' ');
                    return space > 0 ? part.substring(0, space).strip() : part.strip();
                })
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "," + right)
                .orElse("");
    }

    private List<String> splitTopLevel(String value) {
        List<String> out = new ArrayList<>();
        int angle = 0;
        int round = 0;
        int start = 0;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '<') angle++;
            else if (ch == '>') angle = Math.max(0, angle - 1);
            else if (ch == '(') round++;
            else if (ch == ')') round = Math.max(0, round - 1);
            else if (ch == ',' && angle == 0 && round == 0) {
                out.add(value.substring(start, i).strip());
                start = i + 1;
            }
        }
        out.add(value.substring(start).strip());
        return out;
    }

    private String memberId(String ownerQualifiedName, String kind, String name) {
        return "member:" + sanitize(ownerQualifiedName) + ":" + kind + ":" + sanitize(name);
    }

    private String sanitize(String value) {
        return value == null ? "unknown" : value.replaceAll("[^A-Za-z0-9_.:-]", "_");
    }
}
