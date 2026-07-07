package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Enriquece campos y tipos Java únicamente con semántica JPA explícita. */
final class JavaJpaSemanticEnricher {
    private static final List<String> FIELD_ANNOTATIONS = List.of(
            "OneToMany", "ManyToOne", "OneToOne", "ManyToMany", "Embedded", "ElementCollection", "JoinColumn");

    List<String> stereotypes(List<ParsedCodeAnnotation> annotations) {
        List<String> out = new ArrayList<>();
        if (JavaAnnotationSupport.has(annotations, "Entity")) {
            out.add("jpa:entity");
        }
        if (JavaAnnotationSupport.has(annotations, "Embeddable")) {
            out.add("jpa:embeddable");
        }
        return List.copyOf(out);
    }

    List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> annotations) {
        List<ParsedCodeFrameworkFacet> out = new ArrayList<>();
        addFacet(out, annotations, "Entity", "entity");
        addFacet(out, annotations, "Embeddable", "embeddable");
        return List.copyOf(out);
    }

    void enrichFieldMetadata(List<ParsedCodeAnnotation> annotations, Map<String, String> metadata) {
        for (ParsedCodeAnnotation annotation : annotations) {
            String simpleName = JavaAnnotationSupport.simpleName(annotation.name());
            if (FIELD_ANNOTATIONS.contains(simpleName)) {
                metadata.put("jpaAnnotation", simpleName);
                metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.JPA_RELATIONS);
                metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
                annotation.arguments().forEach((key, value) -> {
                    if (!key.isBlank()) {
                        metadata.put("jpa." + key, value);
                    }
                });
            }
        }
    }

    Optional<ParsedCodeMultiplicity> explicitMultiplicity(ParsedCodeMember member) {
        List<ParsedCodeAnnotation> annotations = member.annotationDetails();
        if (JavaAnnotationSupport.hasAny(annotations, "OneToMany", "ManyToMany", "ElementCollection")) {
            return Optional.of(ParsedCodeMultiplicity.many());
        }
        if (JavaAnnotationSupport.hasAny(annotations, "ManyToOne", "OneToOne", "Embedded")) {
            String optional = member.metadata().getOrDefault("jpa.optional", "");
            return Optional.of("false".equalsIgnoreCase(optional)
                    ? ParsedCodeMultiplicity.one()
                    : new ParsedCodeMultiplicity("0", "1", "0..1"));
        }
        return Optional.empty();
    }

    boolean isEntity(List<ParsedCodeAnnotation> annotations) {
        return JavaAnnotationSupport.has(annotations, "Entity");
    }

    boolean detected(List<ParsedCodeAnnotation> annotations) {
        return JavaAnnotationSupport.hasAny(annotations, "Entity", "Table", "Embeddable", "OneToMany", "ManyToOne",
                "OneToOne", "ManyToMany", "Embedded", "ElementCollection", "JoinColumn");
    }

    private void addFacet(List<ParsedCodeFrameworkFacet> out, List<ParsedCodeAnnotation> annotations,
                          String annotation, String kind) {
        if (JavaAnnotationSupport.has(annotations, annotation)) {
            Map<String, String> attributes = new LinkedHashMap<>(JavaAnnotationSupport.args(annotations, annotation));
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "ANNOTATION");
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED");
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "jpa-entity-relations");
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.JPA_RELATIONS);
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
            out.add(new ParsedCodeFrameworkFacet("jpa", kind, attributes,
                    ParsedCodeSourceSpan.none(), ParsedCodeConfidence.HIGH));
        }
    }
}
