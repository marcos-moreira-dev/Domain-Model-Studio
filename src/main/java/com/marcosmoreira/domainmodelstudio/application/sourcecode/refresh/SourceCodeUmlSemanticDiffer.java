package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** Calcula un diff por identidad semántica estable, no por posición visual. */
public final class SourceCodeUmlSemanticDiffer {

    public SourceCodeSemanticDiff compare(UmlClassDiagramDocument previous, UmlClassDiagramDocument current) {
        Objects.requireNonNull(previous, "previous");
        Objects.requireNonNull(current, "current");

        Delta<UmlModuleGroup> modules = delta(previous.modules(), current.modules(), UmlModuleGroup::id);
        Delta<UmlClassNode> classes = delta(previous.classes(), current.classes(), UmlClassNode::id);
        Delta<UmlClassRelation> relations = delta(previous.relations(), current.relations(), UmlClassRelation::id);

        Set<String> affectedModules = new LinkedHashSet<>();
        affectedModules.addAll(modules.added());
        affectedModules.addAll(modules.removed());
        affectedModules.addAll(modules.modified());
        collectAffectedClassModules(previous, current, classes, affectedModules);

        return new SourceCodeSemanticDiff(
                modules.added(), modules.removed(), modules.modified(),
                classes.added(), classes.removed(), classes.modified(),
                relations.added(), relations.removed(), relations.modified(),
                affectedModules);
    }

    private void collectAffectedClassModules(
            UmlClassDiagramDocument previous,
            UmlClassDiagramDocument current,
            Delta<UmlClassNode> classes,
            Set<String> affectedModules
    ) {
        Set<String> changedClassIds = new LinkedHashSet<>();
        changedClassIds.addAll(classes.added());
        changedClassIds.addAll(classes.removed());
        changedClassIds.addAll(classes.modified());
        previous.classes().stream().filter(node -> changedClassIds.contains(node.id()))
                .map(UmlClassNode::moduleId).filter(id -> !id.isBlank()).forEach(affectedModules::add);
        current.classes().stream().filter(node -> changedClassIds.contains(node.id()))
                .map(UmlClassNode::moduleId).filter(id -> !id.isBlank()).forEach(affectedModules::add);
    }

    private <T> Delta<T> delta(java.util.List<T> previous, java.util.List<T> current, Function<T, String> idOf) {
        Map<String, T> before = index(previous, idOf);
        Map<String, T> after = index(current, idOf);
        Set<String> added = new LinkedHashSet<>(after.keySet());
        added.removeAll(before.keySet());
        Set<String> removed = new LinkedHashSet<>(before.keySet());
        removed.removeAll(after.keySet());
        Set<String> modified = new LinkedHashSet<>();
        for (String id : before.keySet()) {
            if (after.containsKey(id) && !Objects.equals(before.get(id), after.get(id))) {
                modified.add(id);
            }
        }
        return new Delta<>(added, removed, modified);
    }

    private <T> Map<String, T> index(java.util.List<T> values, Function<T, String> idOf) {
        Map<String, T> indexed = new LinkedHashMap<>();
        for (T value : values) {
            indexed.put(idOf.apply(value), value);
        }
        return indexed;
    }

    private record Delta<T>(Set<String> added, Set<String> removed, Set<String> modified) { }
}
