package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ExecutableSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginExecutionPhase;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hooks semánticos ejecutables durante la extracción AST Java. */
public interface JavaAstSemanticPlugin extends ExecutableSemanticPlugin {
    @Override
    default SourceLanguage language() { return SourceLanguage.JAVA; }

    @Override
    default SemanticPluginExecutionPhase phase() { return SemanticPluginExecutionPhase.JAVA_AST_EXTRACTION; }

    default List<ParsedCodeMember> syntheticMembers(List<ParsedCodeAnnotation> annotations,
                                                    String ownerQualifiedName,
                                                    String ownerSimpleName,
                                                    List<ParsedCodeMember> realMembers) {
        return List.of();
    }

    default void enrichFieldMetadata(List<ParsedCodeAnnotation> annotations, Map<String, String> metadata) {}
    default void enrichMethodMetadata(List<ParsedCodeAnnotation> annotations, Map<String, String> metadata) {}

    default List<String> endpointLabels(List<ParsedCodeAnnotation> annotations, List<ParsedCodeMember> members) {
        return List.of();
    }

    default void appendTypeMetadata(List<ParsedCodeAnnotation> annotations,
                                    List<ParsedCodeMember> members,
                                    Map<String, String> metadata) {}

    default List<String> stereotypes(List<ParsedCodeAnnotation> annotations) { return List.of(); }
    default List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> annotations,
                                                  List<ParsedCodeMember> members) { return List.of(); }
    default Optional<ParsedCodeMultiplicity> explicitMultiplicity(ParsedCodeMember member) { return Optional.empty(); }
    default boolean detected(List<ParsedCodeAnnotation> annotations) { return false; }
    default String frameworkHint() { return ""; }
}
