package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.traceability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

/** Canonización estable del modelo neutral para huellas; independiente de orden de colecciones. */
final class DeterministicParsedCodeProjectSerializer {
    String serialize(ParsedCodeProject project) {
        StringBuilder out = new StringBuilder();
        out.append("project|").append(text(project.projectName())).append('\n');
        project.sourceRoots().stream().sorted(Comparator.comparing(ParsedCodeSourceRoot::id)).forEach(root -> {
            out.append("root|").append(text(root.id())).append('|').append(root.kind()).append('|');
            root.languageVersions().stream()
                    .sorted(Comparator.comparing(v -> v.language().id() + "|" + v.versionHint()))
                    .forEach(v -> out.append(text(v.language().id())).append(':')
                            .append(text(v.versionHint())).append(':').append(v.strict()).append(','));
            out.append('\n');
        });
        project.modules().stream().sorted(Comparator.comparing(ParsedCodeModule::id)).forEach(module ->
                out.append("module|").append(text(module.id())).append('|')
                        .append(text(module.sourceRootId())).append('|')
                        .append(text(module.qualifiedName())).append('|')
                        .append(text(module.displayName())).append('|')
                        .append(path(module.relativePath())).append('\n'));
        project.types().stream().sorted(Comparator.comparing(ParsedCodeType::id)).forEach(type -> appendType(out, type));
        project.relations().stream().sorted(Comparator
                        .comparing(ParsedCodeRelation::sourceTypeId)
                        .thenComparing(r -> r.kind().name())
                        .thenComparing(ParsedCodeRelation::targetTypeName)
                        .thenComparing(ParsedCodeRelation::id))
                .forEach(relation -> appendRelation(out, relation));
        project.warnings().stream().map(this::stableText).sorted().forEach(w -> out.append("warning|").append(text(w)).append('\n'));
        return out.toString();
    }

    private void appendType(StringBuilder out, ParsedCodeType type) {
        out.append("type|").append(text(type.id())).append('|')
                .append(text(type.sourceRootId())).append('|')
                .append(text(type.moduleId())).append('|')
                .append(type.kind()).append('|')
                .append(text(type.qualifiedName())).append('|')
                .append(text(type.packageName())).append('|')
                .append(path(type.sourcePath())).append('|')
                .append(type.confidence()).append('|')
                .append(sorted(type.modifiers().stream().map(Enum::name).toList())).append('|')
                .append(sorted(type.stereotypes())).append('|')
                .append(sorted(type.annotations().stream().map(Object::toString).toList())).append('\n');
        if (!type.metadata().isEmpty()) out.append("metadata|").append(metadata(type.metadata())).append('\n');
        type.frameworkFacets().stream().sorted(Comparator
                        .comparing((ParsedCodeFrameworkFacet f) -> f.framework() + "|" + f.kind())
                        .thenComparing(f -> new TreeMap<>(f.attributes()).toString()))
                .forEach(f -> out.append("facet|").append(text(f.framework())).append('|')
                        .append(text(f.kind())).append('|').append(f.confidence()).append('|')
                        .append(metadata(f.attributes())).append('\n'));
        type.imports().stream().sorted(Comparator.comparing(i -> i.qualifiedName() + "|" + i.alias() + "|" + i.rawName()))
                .forEach(i -> out.append("import|").append(text(i.rawName())).append('|')
                        .append(text(i.qualifiedName())).append('|').append(text(i.alias())).append('|')
                        .append(i.wildcard()).append('|').append(i.staticImport()).append('\n'));
        type.members().stream().sorted(Comparator.comparing(ParsedCodeMember::id)).forEach(m -> {
            out.append("member|").append(text(m.id())).append('|').append(m.kind()).append('|')
                    .append(text(m.name())).append('|').append(text(m.type())).append('|')
                    .append(text(m.signature())).append('|').append(m.visibility()).append('|')
                    .append(sorted(m.modifiers().stream().map(Enum::name).toList())).append('|')
                    .append(typeRef(m.typeRef())).append('|')
                    .append(sorted(m.annotations().stream().map(Object::toString).toList())).append('\n');
            if (!m.metadata().isEmpty()) out.append("member-metadata|").append(metadata(m.metadata())).append('\n');
        });
    }

    private void appendRelation(StringBuilder out, ParsedCodeRelation relation) {
        out.append("relation|").append(text(relation.id())).append('|')
                .append(text(relation.sourceTypeId())).append('|').append(relation.kind()).append('|')
                .append(text(relation.targetTypeName())).append('|').append(relation.confidence()).append('|')
                .append(text(relation.sourceMultiplicity().label())).append('|')
                .append(text(relation.targetMultiplicity().label())).append('|')
                .append(typeRef(relation.targetTypeRef())).append('|')
                .append(text(relation.description())).append('\n');
        if (!relation.metadata().isEmpty()) out.append("relation-metadata|").append(metadata(relation.metadata())).append('\n');
        relation.evidence().stream().sorted(Comparator
                        .comparing(ParsedCodeRelationEvidence::reason)
                        .thenComparing(ParsedCodeRelationEvidence::sourceMemberId)
                        .thenComparing(ParsedCodeRelationEvidence::sourceExpression))
                .forEach(e -> out.append("evidence|").append(text(e.reason())).append('|')
                        .append(text(e.sourceMemberId())).append('|').append(text(e.sourceExpression())).append('|')
                        .append(e.confidence()).append('|').append(metadata(e.metadata())).append('\n'));
    }

    private String metadata(Map<String, String> values) {
        return new TreeMap<>(values == null ? Map.of() : values).entrySet().stream()
                .map(e -> text(e.getKey()) + '=' + text(stableText(e.getValue())))
                .collect(Collectors.joining(","));
    }

    private String typeRef(ParsedCodeTypeRef ref) {
        if (ref == null || !ref.isKnown()) return "";
        return text(ref.rawText()) + "{simple=" + text(ref.simpleName())
                + ",qualified=" + text(ref.qualifiedName())
                + ",array=" + ref.arrayLike() + ",collection=" + ref.collectionLike()
                + ",optional=" + ref.optionalLike() + ",args="
                + ref.typeArguments().stream().map(this::typeRef).collect(Collectors.joining(",", "[", "]")) + '}';
    }

    private String sorted(List<String> values) {
        return (values == null ? List.<String>of() : values).stream().map(this::text).sorted()
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String path(Path value) {
        if (value == null) return "";
        Path normalized = value.normalize();
        if (!normalized.isAbsolute()) return text(normalized.toString());
        Path name = normalized.getFileName();
        return "<ABS>/" + text(name == null ? "" : name.toString());
    }

    private String stableText(String value) {
        String normalized = value == null ? "" : value.replace('\\', '/');
        normalized = normalized.replaceAll("(?i)(?:[A-Z]:/|/)(?:[^|;\\n]+/)+([^/|;\\n]+)", "<ABS>/$1");
        return normalized;
    }

    private String text(String value) {
        return (value == null ? "" : value).replace('\\', '/').replace("\r", " ").replace("\n", " ").strip();
    }
}
