package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Une fragmentos cacheados por archivo antes de la normalización global. */
final class ParsedCodeProjectFragmentMerger {
    ParsedCodeProject merge(String projectName, List<ParsedCodeProject> fragments) {
        Map<String, ParsedCodeSourceRoot> roots = new LinkedHashMap<>();
        Map<String, ParsedCodeModule> modules = new LinkedHashMap<>();
        Map<String, ParsedCodeType> types = new LinkedHashMap<>();
        Map<String, ParsedCodeRelation> relations = new LinkedHashMap<>();
        Map<String, String> warnings = new LinkedHashMap<>();

        for (ParsedCodeProject fragment : fragments == null ? List.<ParsedCodeProject>of() : fragments) {
            fragment.sourceRoots().forEach(item -> roots.putIfAbsent(item.id(), item));
            fragment.modules().forEach(item -> modules.putIfAbsent(item.id(), item));
            fragment.types().forEach(item -> types.putIfAbsent(item.id(), item));
            fragment.relations().forEach(item -> relations.putIfAbsent(item.id(), item));
            fragment.warnings().forEach(item -> warnings.putIfAbsent(item, item));
        }
        return new ParsedCodeProject(
                projectName == null || projectName.isBlank() ? "Proyecto incremental" : projectName,
                List.copyOf(roots.values()),
                List.copyOf(modules.values()),
                List.copyOf(types.values()),
                List.copyOf(relations.values()),
                List.copyOf(warnings.values()));
    }
}
