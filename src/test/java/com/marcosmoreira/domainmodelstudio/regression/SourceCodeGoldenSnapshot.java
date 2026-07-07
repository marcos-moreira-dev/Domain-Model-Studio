package com.marcosmoreira.domainmodelstudio.regression;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRef;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassMember;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Serializador de snapshots de regresión para código → modelo neutral → UML.
 *
 * <p>Ordena todas las colecciones relevantes, normaliza separadores de ruta y reemplaza
 * raíces absolutas por tokens estables. Los snapshots no incluyen la fecha documental UML,
 * que es deliberadamente volátil.</p>
 */
final class SourceCodeGoldenSnapshot {
    private static final String SNAPSHOT_VERSION = "2";
    private static final Pattern EXPLICIT_ABSOLUTE_PATH = Pattern.compile(
            "(?i)((?:ruta absoluta|absolute path):\\s*)([^;|\\n]+)");
    private static final Pattern SOURCE_ROOT_PATH = Pattern.compile(
            "(?i)(source root path:\\s*)([^;|\\n]+)");
    private static final Pattern SOURCE_PATH = Pattern.compile(
            "(?i)(ruta:\\s*)([^;|\\n]+)");

    private SourceCodeGoldenSnapshot() {
    }

    static String neutral(ParsedCodeProject project) {
        StringBuilder out = new StringBuilder();
        line(out, "snapshotVersion", SNAPSHOT_VERSION);
        line(out, "kind", "parsed-code-project");
        line(out, "project", project.projectName());

        out.append("roots:\n");
        project.sourceRoots().stream()
                .sorted(Comparator.comparing(ParsedCodeSourceRoot::id))
                .forEach(root -> out.append("  root|")
                        .append(clean(root.id())).append('|')
                        .append(root.kind()).append('|')
                        .append(root.languageVersions().stream()
                                .sorted(Comparator.comparing(version -> version.language().id() + ":" + version.versionHint()))
                                .map(version -> clean(version.language().id()) + ":" + clean(version.versionHint()) + ":strict=" + version.strict())
                                .collect(Collectors.joining(",")))
                        .append('\n'));

        out.append("modules:\n");
        project.modules().stream()
                .sorted(Comparator.comparing(module -> module.id()))
                .forEach(module -> out.append("  module|")
                        .append(clean(module.id())).append('|')
                        .append(clean(module.sourceRootId())).append('|')
                        .append(clean(module.qualifiedName())).append('|')
                        .append(clean(module.displayName())).append('|')
                        .append(clean(pathText(module.relativePath(), project, module.sourceRootId())))
                        .append('\n'));

        out.append("types:\n");
        project.types().stream()
                .sorted(Comparator.comparing(ParsedCodeType::id))
                .forEach(type -> appendType(out, project, type));

        out.append("relations:\n");
        project.relations().stream()
                .sorted(Comparator
                        .comparing(ParsedCodeRelation::sourceTypeId)
                        .thenComparing(relation -> relation.kind().name())
                        .thenComparing(ParsedCodeRelation::targetTypeName)
                        .thenComparing(ParsedCodeRelation::id))
                .forEach(relation -> appendRelation(out, project, relation));

        out.append("warnings:\n");
        project.warnings().stream().sorted().forEach(warning -> out.append("  warning|")
                .append(clean(stabilize(warning, project))).append('\n'));
        return out.toString();
    }

    static String uml(UmlClassDiagramDocument document) {
        StringBuilder out = new StringBuilder();
        line(out, "snapshotVersion", SNAPSHOT_VERSION);
        line(out, "kind", "uml-class-document");
        line(out, "project", document.projectName());
        line(out, "version", document.version());

        out.append("modules:\n");
        document.modules().stream()
                .sorted(Comparator.comparing(module -> module.id()))
                .forEach(module -> out.append("  module|")
                        .append(clean(module.id())).append('|')
                        .append(clean(module.displayName())).append('|')
                        .append(clean(module.path())).append('|')
                        .append(cleanUml(module.description())).append('|')
                        .append(cleanUml(module.notes()))
                        .append('\n'));

        out.append("classes:\n");
        document.classes().stream()
                .sorted(Comparator.comparing(UmlClassNode::id))
                .forEach(node -> appendUmlClass(out, node));

        out.append("relations:\n");
        document.relations().stream()
                .sorted(Comparator.comparing(UmlClassRelation::sourceClassId)
                        .thenComparing(relation -> relation.kind().name())
                        .thenComparing(UmlClassRelation::targetClassId)
                        .thenComparing(UmlClassRelation::id))
                .forEach(relation -> out.append("  relation|")
                        .append(clean(relation.id())).append('|')
                        .append(clean(relation.sourceClassId())).append('|')
                        .append(relation.kind()).append('|')
                        .append(clean(relation.targetClassId())).append('|')
                        .append(cleanUml(relation.label())).append('|')
                        .append(cleanUml(relation.description())).append('|')
                        .append(cleanUml(relation.notes()))
                        .append('\n'));

        out.append("views:\n");
        document.views().stream()
                .sorted(Comparator.comparing(view -> view.id()))
                .forEach(view -> out.append("  view|")
                        .append(clean(view.id())).append('|')
                        .append(view.kind()).append('|')
                        .append(clean(view.displayName())).append('|')
                        .append("roots=").append(sorted(view.sourceRootIds())).append('|')
                        .append("modules=").append(sorted(view.moduleIds())).append('|')
                        .append("classes=").append(sorted(view.classIds())).append('|')
                        .append("relations=").append(sorted(view.relationIds()))
                        .append('\n'));
        out.append("notes=").append(cleanUml(document.notes())).append('\n');
        return out.toString();
    }

    private static void appendType(StringBuilder out, ParsedCodeProject project, ParsedCodeType type) {
        out.append("  type|")
                .append(clean(type.id())).append('|')
                .append(clean(type.sourceRootId())).append('|')
                .append(clean(type.moduleId())).append('|')
                .append(type.kind()).append('|')
                .append(clean(type.qualifiedName())).append('|')
                .append(clean(type.packageName())).append('|')
                .append(clean(pathText(type.sourcePath(), project, type.sourceRootId()))).append('|')
                .append("confidence=").append(type.confidence()).append('|')
                .append("modifiers=").append(sorted(type.modifiers().stream().map(Enum::name).toList())).append('|')
                .append("stereotypes=").append(sorted(type.stereotypes())).append('|')
                .append("annotations=").append(sorted(type.annotations()))
                .append('\n');

        if (!type.metadata().isEmpty()) {
            out.append("    metadata|").append(metadata(type.metadata(), project)).append('\n');
        }
        type.frameworkFacets().stream()
                .sorted(Comparator.comparing((ParsedCodeFrameworkFacet facet) -> facet.framework() + ":" + facet.kind())
                        .thenComparing(facet -> new TreeMap<>(facet.attributes()).toString()))
                .forEach(facet -> out.append("    facet|")
                        .append(clean(facet.framework())).append('|')
                        .append(clean(facet.kind())).append('|')
                        .append("confidence=").append(facet.confidence()).append('|')
                        .append(metadata(facet.attributes(), project))
                        .append('\n'));
        type.imports().stream()
                .sorted(Comparator.comparing(importItem -> importItem.qualifiedName() + "|" + importItem.alias() + "|" + importItem.rawName()))
                .forEach(importItem -> out.append("    import|")
                        .append(clean(importItem.rawName())).append("->")
                        .append(clean(importItem.qualifiedName())).append('|')
                        .append("alias=").append(clean(importItem.alias())).append('|')
                        .append("wildcard=").append(importItem.wildcard()).append('|')
                        .append("static=").append(importItem.staticImport())
                        .append('\n'));
        type.members().stream()
                .sorted(Comparator.comparing(ParsedCodeMember::id))
                .forEach(member -> appendMember(out, project, member));
    }

    private static void appendMember(StringBuilder out, ParsedCodeProject project, ParsedCodeMember member) {
        out.append("    member|")
                .append(clean(member.id())).append('|')
                .append(member.kind()).append('|')
                .append(clean(member.name())).append('|')
                .append(clean(member.type())).append('|')
                .append(clean(member.signature())).append('|')
                .append(member.visibility()).append('|')
                .append("confidence=").append(member.confidence()).append('|')
                .append("modifiers=").append(sorted(member.modifiers().stream().map(Enum::name).toList())).append('|')
                .append("annotations=").append(sorted(member.annotations())).append('|')
                .append("typeRef=").append(typeRef(member.typeRef()))
                .append('\n');
        if (!member.metadata().isEmpty()) {
            out.append("      metadata|").append(metadata(member.metadata(), project)).append('\n');
        }
    }

    private static void appendRelation(StringBuilder out, ParsedCodeProject project, ParsedCodeRelation relation) {
        out.append("  relation|")
                .append(clean(relation.id())).append('|')
                .append(clean(relation.sourceTypeId())).append('|')
                .append(relation.kind()).append('|')
                .append(clean(relation.targetTypeName())).append('|')
                .append("confidence=").append(relation.confidence()).append('|')
                .append("sourceMultiplicity=").append(clean(relation.sourceMultiplicity().label())).append('|')
                .append("targetMultiplicity=").append(clean(relation.targetMultiplicity().label())).append('|')
                .append("targetRef=").append(typeRef(relation.targetTypeRef())).append('|')
                .append("description=").append(clean(relation.description()))
                .append('\n');
        if (!relation.metadata().isEmpty()) {
            out.append("    metadata|").append(metadata(relation.metadata(), project)).append('\n');
        }
        relation.evidence().stream()
                .sorted(Comparator.comparing(ParsedCodeRelationEvidence::reason)
                        .thenComparing(ParsedCodeRelationEvidence::sourceMemberId)
                        .thenComparing(ParsedCodeRelationEvidence::sourceExpression))
                .forEach(evidence -> out.append("    evidence|")
                        .append(clean(evidence.reason())).append('|')
                        .append(clean(evidence.sourceMemberId())).append('|')
                        .append(clean(evidence.sourceExpression())).append('|')
                        .append("confidence=").append(evidence.confidence()).append('|')
                        .append(metadata(evidence.metadata(), project))
                        .append('\n'));
    }

    private static void appendUmlClass(StringBuilder out, UmlClassNode node) {
        out.append("  class|")
                .append(clean(node.id())).append('|')
                .append(clean(node.moduleId())).append('|')
                .append(node.kind()).append('|')
                .append(clean(node.displayName())).append('|')
                .append(clean(node.packageName())).append('|')
                .append(node.visibility()).append('|')
                .append(cleanUml(node.responsibility())).append('|')
                .append(cleanUml(node.description())).append('|')
                .append(cleanUml(node.notes()))
                .append('\n');
        node.members().stream()
                .sorted(Comparator.comparing(UmlClassMember::id))
                .forEach(member -> out.append("    member|")
                        .append(clean(member.id())).append('|')
                        .append(member.kind()).append('|')
                        .append(clean(member.name())).append('|')
                        .append(clean(member.type())).append('|')
                        .append(clean(member.signature())).append('|')
                        .append(member.visibility()).append('|')
                        .append("static=").append(member.staticMember()).append('|')
                        .append(cleanUml(member.description()))
                        .append('\n'));
    }

    private static String pathText(Path path, ParsedCodeProject project, String sourceRootId) {
        if (path == null) return "";
        Path normalized = path.normalize();
        if (!normalized.isAbsolute()) return clean(normalized.toString());
        ParsedCodeSourceRoot root = project.sourceRoots().stream()
                .filter(item -> item.id().equals(sourceRootId))
                .findFirst().orElse(null);
        if (root != null) {
            Path rootPath = root.path().toAbsolutePath().normalize();
            if (normalized.startsWith(rootPath)) {
                return clean(rootPath.relativize(normalized).toString());
            }
        }
        return "<ABS>/" + clean(normalized.getFileName() == null ? normalized.toString() : normalized.getFileName().toString());
    }

    private static String metadata(Map<String, String> values, ParsedCodeProject project) {
        Map<String, String> sorted = new TreeMap<>();
        values.forEach((key, value) -> sorted.put(clean(key), clean(stabilize(value, project))));
        return sorted.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(","));
    }

    private static String stabilize(String value, ParsedCodeProject project) {
        String out = value == null ? "" : value.replace('\\', '/');
        Map<String, String> replacements = new LinkedHashMap<>();
        project.sourceRoots().stream()
                .sorted(Comparator.comparingInt((ParsedCodeSourceRoot root) -> root.path().toAbsolutePath().normalize().toString().length()).reversed())
                .forEach(root -> replacements.put(
                        root.path().toAbsolutePath().normalize().toString().replace('\\', '/'),
                        "<ROOT:" + clean(root.id()) + ">"));
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            out = out.replace(entry.getKey(), entry.getValue());
        }
        return out;
    }

    private static String typeRef(ParsedCodeTypeRef ref) {
        if (ref == null || !ref.isKnown()) return "";
        List<String> args = ref.typeArguments().stream().map(SourceCodeGoldenSnapshot::typeRef).toList();
        return clean(ref.rawText()) + "{simple=" + clean(ref.simpleName())
                + ",qualified=" + clean(ref.qualifiedName())
                + ",array=" + ref.arrayLike()
                + ",collection=" + ref.collectionLike()
                + ",optional=" + ref.optionalLike()
                + ",args=[" + String.join(",", args) + "]}";
    }

    private static String sorted(List<String> values) {
        List<String> copy = new ArrayList<>(values == null ? List.of() : values);
        copy.replaceAll(SourceCodeGoldenSnapshot::clean);
        copy.sort(String::compareTo);
        return "[" + String.join(",", copy) + "]";
    }

    private static void line(StringBuilder out, String key, String value) {
        out.append(key).append('=').append(clean(value)).append('\n');
    }

    private static String cleanUml(String value) {
        String stabilized = value == null ? "" : value.replace('\\', '/');
        stabilized = EXPLICIT_ABSOLUTE_PATH.matcher(stabilized).replaceAll("$1<ABS>");
        stabilized = redactAbsoluteLabeledPaths(stabilized, SOURCE_ROOT_PATH);
        stabilized = redactAbsoluteLabeledPaths(stabilized, SOURCE_PATH);
        return clean(stabilized);
    }

    private static String redactAbsoluteLabeledPaths(String value, Pattern pattern) {
        Matcher matcher = pattern.matcher(value);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String rawCandidate = matcher.group(2);
            String candidate = rawCandidate.strip();
            String trailingWhitespace = rawCandidate.substring(candidate.length());
            String replacement = isAbsolutePathText(candidate)
                    ? matcher.group(1) + "<ABS>" + trailingWhitespace
                    : matcher.group();
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static boolean isAbsolutePathText(String value) {
        if (value == null || value.isBlank()) return false;
        String normalized = value.replace('\\', '/').strip();
        return normalized.startsWith("/")
                || normalized.startsWith("//")
                || normalized.startsWith("~/")
                || normalized.startsWith("${USER_HOME}/")
                || normalized.startsWith("${HOME}/")
                || normalized.startsWith("%USERPROFILE%/")
                || normalized.matches("^[A-Za-z]:/.*");
    }

    private static String clean(String value) {
        if (value == null) return "";
        return value.replace('\\', '/')
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n")
                .replace('|', '¦')
                .strip();
    }
}
