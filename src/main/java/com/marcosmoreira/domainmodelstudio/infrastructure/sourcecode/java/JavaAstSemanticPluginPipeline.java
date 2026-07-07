package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Ejecuta plugins Java en orden estable, sin wiring de frameworks dentro del extractor. */
final class JavaAstSemanticPluginPipeline {
    private final List<JavaAstSemanticPlugin> plugins;

    JavaAstSemanticPluginPipeline(List<JavaAstSemanticPlugin> plugins) {
        this.plugins = List.copyOf(plugins == null ? List.of() : plugins);
    }

    List<ParsedCodeMember> syntheticMembers(List<ParsedCodeAnnotation> annotations,
                                            String ownerQualifiedName,
                                            String ownerSimpleName,
                                            List<ParsedCodeMember> realMembers) {
        List<ParsedCodeMember> out = new ArrayList<>();
        for (JavaAstSemanticPlugin plugin : plugins) {
            out.addAll(plugin.syntheticMembers(annotations, ownerQualifiedName, ownerSimpleName, realMembers));
        }
        return List.copyOf(out);
    }

    void enrichFieldMetadata(List<ParsedCodeAnnotation> annotations, Map<String, String> metadata) {
        plugins.forEach(plugin -> plugin.enrichFieldMetadata(annotations, metadata));
    }

    void enrichMethodMetadata(List<ParsedCodeAnnotation> annotations, Map<String, String> metadata) {
        plugins.forEach(plugin -> plugin.enrichMethodMetadata(annotations, metadata));
    }

    List<String> endpointLabels(List<ParsedCodeAnnotation> annotations, List<ParsedCodeMember> members) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        plugins.forEach(plugin -> out.addAll(plugin.endpointLabels(annotations, members)));
        return List.copyOf(out);
    }

    void appendTypeMetadata(List<ParsedCodeAnnotation> annotations,
                            List<ParsedCodeMember> members,
                            Map<String, String> metadata) {
        plugins.forEach(plugin -> plugin.appendTypeMetadata(annotations, members, metadata));
    }

    List<String> stereotypes(List<ParsedCodeAnnotation> annotations) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        plugins.forEach(plugin -> out.addAll(plugin.stereotypes(annotations)));
        return List.copyOf(out);
    }

    List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> annotations, List<ParsedCodeMember> members) {
        List<ParsedCodeFrameworkFacet> out = new ArrayList<>();
        plugins.forEach(plugin -> out.addAll(plugin.facets(annotations, members)));
        return List.copyOf(out);
    }

    Optional<ParsedCodeMultiplicity> explicitMultiplicity(ParsedCodeMember member) {
        for (JavaAstSemanticPlugin plugin : plugins) {
            Optional<ParsedCodeMultiplicity> value = plugin.explicitMultiplicity(member);
            if (value.isPresent()) return value;
        }
        return Optional.empty();
    }

    String frameworkHint(List<ParsedCodeAnnotation> annotations) {
        return plugins.stream()
                .filter(plugin -> plugin.detected(annotations))
                .map(JavaAstSemanticPlugin::frameworkHint)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .reduce((left, right) -> left + "," + right)
                .orElse("");
    }
}
