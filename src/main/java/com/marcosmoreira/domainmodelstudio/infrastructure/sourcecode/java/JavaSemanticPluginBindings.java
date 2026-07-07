package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Bindings ejecutables de los plugins Java incluidos en esta distribución. */
public final class JavaSemanticPluginBindings {
    private JavaSemanticPluginBindings() {}

    public static List<JavaAstSemanticPlugin> create() {
        return List.of(new SpringPlugin(), new JpaPlugin(), new LombokPlugin());
    }

    private static final class SpringPlugin implements JavaAstSemanticPlugin {
        private final JavaSpringSemanticEnricher delegate = new JavaSpringSemanticEnricher();
        @Override public String pluginId() { return SemanticPluginIds.SPRING_CORE_WEB; }
        @Override public int order() { return 100; }
        @Override public List<String> stereotypes(List<ParsedCodeAnnotation> a) { return delegate.stereotypes(a); }
        @Override public List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> a, List<ParsedCodeMember> m) { return delegate.facets(a, m); }
        @Override public void enrichMethodMetadata(List<ParsedCodeAnnotation> a, Map<String, String> m) { delegate.enrichMethodMetadata(a, m); }
        @Override public List<String> endpointLabels(List<ParsedCodeAnnotation> a, List<ParsedCodeMember> m) { return delegate.endpointLabels(a, m); }
        @Override public boolean detected(List<ParsedCodeAnnotation> a) { return delegate.detected(a); }
        @Override public String frameworkHint() { return "spring"; }
    }

    private static final class JpaPlugin implements JavaAstSemanticPlugin {
        private final JavaJpaSemanticEnricher delegate = new JavaJpaSemanticEnricher();
        @Override public String pluginId() { return SemanticPluginIds.JPA_RELATIONS; }
        @Override public int order() { return 200; }
        @Override public List<String> stereotypes(List<ParsedCodeAnnotation> a) { return delegate.stereotypes(a); }
        @Override public List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> a, List<ParsedCodeMember> m) { return delegate.facets(a); }
        @Override public void enrichFieldMetadata(List<ParsedCodeAnnotation> a, Map<String, String> m) { delegate.enrichFieldMetadata(a, m); }
        @Override public Optional<ParsedCodeMultiplicity> explicitMultiplicity(ParsedCodeMember m) { return delegate.explicitMultiplicity(m); }
        @Override public boolean detected(List<ParsedCodeAnnotation> a) { return delegate.detected(a); }
        @Override public String frameworkHint() { return "jpa"; }
        @Override public void appendTypeMetadata(List<ParsedCodeAnnotation> a, List<ParsedCodeMember> m, Map<String, String> metadata) {
            if (delegate.isEntity(a)) metadata.put("jpaEntity", "true");
        }
    }

    private static final class LombokPlugin implements JavaAstSemanticPlugin {
        private final JavaLombokSemanticEnricher delegate = new JavaLombokSemanticEnricher();
        @Override public String pluginId() { return SemanticPluginIds.LOMBOK_GENERATED_MEMBERS; }
        @Override public int order() { return 300; }
        @Override public List<ParsedCodeMember> syntheticMembers(List<ParsedCodeAnnotation> a, String q, String s, List<ParsedCodeMember> m) { return delegate.syntheticMembers(a, q, s, m); }
        @Override public List<String> stereotypes(List<ParsedCodeAnnotation> a) { return delegate.stereotypes(a); }
        @Override public List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> a, List<ParsedCodeMember> m) { return delegate.facets(a, m); }
        @Override public boolean detected(List<ParsedCodeAnnotation> a) { return delegate.detected(a); }
        @Override public String frameworkHint() { return "lombok"; }
        @Override public void appendTypeMetadata(List<ParsedCodeAnnotation> a, List<ParsedCodeMember> m, Map<String, String> metadata) {
            delegate.profile(a).ifPresent(profile -> metadata.put("lombokProfile", profile));
        }
    }
}
