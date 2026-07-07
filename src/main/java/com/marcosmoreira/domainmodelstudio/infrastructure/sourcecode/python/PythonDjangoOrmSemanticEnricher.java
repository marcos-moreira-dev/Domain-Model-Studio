package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRef;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Enriquece el modelo neutral Python con semántica Django ORM demostrada por imports y llamadas AST. */
final class PythonDjangoOrmSemanticEnricher {
    private static final String FRAMEWORK = "django-orm";
    private static final String DJANGO_MODELS = "django.db.models";
    private static final Set<String> RELATION_FIELDS = Set.of("ForeignKey", "OneToOneField", "ManyToManyField");
    private static final Set<String> SCALAR_FIELDS = Set.of(
            "AutoField", "BigAutoField", "BigIntegerField", "BinaryField", "BooleanField", "CharField",
            "DateField", "DateTimeField", "DecimalField", "DurationField", "EmailField", "FileField",
            "FilePathField", "FloatField", "GenericIPAddressField", "ImageField", "IntegerField", "JSONField",
            "PositiveBigIntegerField", "PositiveIntegerField", "PositiveSmallIntegerField", "SlugField",
            "SmallAutoField", "SmallIntegerField", "TextField", "TimeField", "URLField", "UUIDField");

    ParsedCodeProject enrich(ParsedCodeProject project) {
        if (project == null || project.types().isEmpty()) {
            return project;
        }
        Set<String> modelTypeIds = detectModelTypes(project);
        if (modelTypeIds.isEmpty()) {
            return project;
        }
        Set<String> abstractModelIds = detectAbstractModels(project, modelTypeIds);
        List<ParsedCodeRelation> relations = new ArrayList<>(project.relations());
        Set<String> relationIds = new HashSet<>();
        relations.forEach(relation -> relationIds.add(relation.id()));
        List<ParsedCodeType> types = new ArrayList<>(project.types().size());

        for (ParsedCodeType type : project.types()) {
            if (!modelTypeIds.contains(type.id())) {
                types.add(type);
                continue;
            }
            boolean abstractModel = abstractModelIds.contains(type.id());
            List<ParsedCodeMember> members = new ArrayList<>(type.members().size());
            for (ParsedCodeMember member : type.members()) {
                FieldCall fieldCall = fieldCall(type, member).orElse(null);
                if (fieldCall == null) {
                    members.add(member);
                    continue;
                }
                ParsedCodeMember enrichedMember = enrichMember(member, fieldCall);
                members.add(enrichedMember);
                if (RELATION_FIELDS.contains(fieldCall.kind())) {
                    relationFor(type, enrichedMember, fieldCall).ifPresent(relation -> {
                        if (relationIds.add(relation.id())) {
                            relations.add(relation);
                        }
                    });
                }
            }
            types.add(enrichType(type, members, abstractModel));
        }
        return new ParsedCodeProject(
                project.projectName(), project.sourceRoots(), project.modules(), types, relations, project.warnings());
    }

    private static Set<String> detectModelTypes(ParsedCodeProject project) {
        Set<String> models = new LinkedHashSet<>();
        Map<String, ParsedCodeType> byId = new HashMap<>();
        project.types().forEach(type -> byId.put(type.id(), type));

        for (ParsedCodeType type : project.types()) {
            boolean direct = project.relations().stream()
                    .filter(relation -> relation.sourceTypeId().equals(type.id()))
                    .filter(relation -> relation.kind() == ParsedCodeRelationKind.EXTENDS)
                    .map(relation -> relation.metadata().getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE,
                            relation.targetTypeRef().displayName()))
                    .map(source -> resolveImportedSymbol(type.imports(), source))
                    .anyMatch("django.db.models.Model"::equals);
            if (direct) {
                models.add(type.id());
            }
        }

        boolean changed;
        do {
            changed = false;
            for (ParsedCodeType type : project.types()) {
                if (models.contains(type.id())) continue;
                for (ParsedCodeRelation relation : project.relations()) {
                    if (!relation.sourceTypeId().equals(type.id()) || relation.kind() != ParsedCodeRelationKind.EXTENDS) {
                        continue;
                    }
                    Optional<ParsedCodeType> target = resolveProjectType(project.types(), type, relation.targetTypeName());
                    if (target.isPresent() && models.contains(target.get().id()) && models.add(type.id())) {
                        changed = true;
                    }
                }
            }
        } while (changed);
        return Set.copyOf(models);
    }

    private static Set<String> detectAbstractModels(ParsedCodeProject project, Set<String> modelTypeIds) {
        Set<String> abstractIds = new HashSet<>();
        for (ParsedCodeType model : project.types()) {
            if (!modelTypeIds.contains(model.id())) continue;
            String metaQualifiedName = model.qualifiedName() + ".Meta";
            project.types().stream()
                    .filter(type -> type.qualifiedName().equals(metaQualifiedName))
                    .flatMap(type -> type.members().stream())
                    .filter(member -> member.name().equals("abstract"))
                    .map(member -> member.metadata().getOrDefault("python.assignmentValue", ""))
                    .filter(PythonDjangoOrmSemanticEnricher::truthy)
                    .findFirst()
                    .ifPresent(ignored -> abstractIds.add(model.id()));
        }
        return Set.copyOf(abstractIds);
    }

    private static ParsedCodeType enrichType(ParsedCodeType type, List<ParsedCodeMember> members, boolean abstractModel) {
        LinkedHashMap<String, String> metadata = new LinkedHashMap<>(type.metadata());
        metadata.put(ParsedCodeMetadataKeys.FRAMEWORK_HINT, FRAMEWORK);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "FRAMEWORK_API");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "django-orm-models-fields-relations");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.DJANGO_ORM);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
        metadata.put("django.model", "true");
        metadata.put("django.abstractModel", Boolean.toString(abstractModel));

        LinkedHashSet<String> stereotypes = new LinkedHashSet<>(type.stereotypes());
        stereotypes.add("django:model");
        if (abstractModel) stereotypes.add("django:abstract-model");

        List<ParsedCodeModifier> modifiers = new ArrayList<>(type.modifiers());
        if (abstractModel && !modifiers.contains(ParsedCodeModifier.ABSTRACT)) {
            modifiers.add(ParsedCodeModifier.ABSTRACT);
        }

        List<ParsedCodeFrameworkFacet> facets = new ArrayList<>(type.frameworkFacets());
        if (facets.stream().noneMatch(facet -> facet.matches(FRAMEWORK, "model"))) {
            facets.add(new ParsedCodeFrameworkFacet(
                    FRAMEWORK,
                    "model",
                    Map.of(
                            ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "FRAMEWORK_API",
                            ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED",
                            ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "django-orm-models-fields-relations",
                            ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.DJANGO_ORM,
                            ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1,
                            "abstract", Boolean.toString(abstractModel)),
                    type.sourceSpan(),
                    ParsedCodeConfidence.HIGH));
        }

        return new ParsedCodeType(
                type.id(), type.sourceRootId(), type.moduleId(), type.qualifiedName(), type.simpleName(), type.kind(),
                type.sourcePath(), type.packageName(), members, type.annotations(), metadata, type.imports(),
                type.annotationDetails(), modifiers, List.copyOf(stereotypes), facets, type.sourceSpan(), type.confidence());
    }

    private static ParsedCodeMember enrichMember(ParsedCodeMember member, FieldCall fieldCall) {
        LinkedHashMap<String, String> metadata = new LinkedHashMap<>(member.metadata());
        metadata.put(ParsedCodeMetadataKeys.FRAMEWORK_HINT, FRAMEWORK);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "FRAMEWORK_API");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "django-orm-fields");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.DJANGO_ORM);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
        metadata.put("django.ormField", "true");
        metadata.put("django.fieldKind", fieldCall.kind());
        copyKeyword(metadata, member.metadata(), "null");
        copyKeyword(metadata, member.metadata(), "blank");
        copyKeyword(metadata, member.metadata(), "primary_key");
        copyKeyword(metadata, member.metadata(), "unique");
        copyKeyword(metadata, member.metadata(), "related_name");
        copyKeyword(metadata, member.metadata(), "through");
        copyKeyword(metadata, member.metadata(), "on_delete");
        copyKeyword(metadata, member.metadata(), "to_field");
        copyKeyword(metadata, member.metadata(), "db_constraint");
        if (!fieldCall.targetRaw().isBlank()) metadata.put("django.targetRaw", fieldCall.targetRaw());

        return new ParsedCodeMember(
                member.id(), member.kind(), member.name(), member.type(), member.signature(), member.visibility(),
                member.annotations(), metadata, member.typeRef(), member.annotationDetails(), member.modifiers(),
                member.sourceSpan(), member.confidence());
    }

    private static Optional<ParsedCodeRelation> relationFor(
            ParsedCodeType source,
            ParsedCodeMember member,
            FieldCall fieldCall
    ) {
        String target = targetName(fieldCall.targetRaw(), source.simpleName());
        if (target.isBlank()) return Optional.empty();
        String pattern = switch (fieldCall.kind()) {
            case "ForeignKey" -> "django-foreign-key";
            case "OneToOneField" -> "django-one-to-one";
            case "ManyToManyField" -> "django-many-to-many";
            default -> "django-related-field";
        };
        LinkedHashMap<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ParsedCodeMetadataKeys.LANGUAGE, "python");
        metadata.put(ParsedCodeMetadataKeys.FRAMEWORK_HINT, FRAMEWORK);
        metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, pattern);
        metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, member.name());
        metadata.put(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, fieldCall.targetRaw());
        metadata.put(ParsedCodeMetadataKeys.RELATION_OWNERSHIP_HINT, "orm-reference");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "django-orm-relations");
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.DJANGO_ORM);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
        metadata.put("django.fieldKind", fieldCall.kind());
        copyDjangoMetadata(metadata, member.metadata(), "null", "blank", "unique", "related_name", "through",
                "on_delete", "to_field", "db_constraint");
        metadata = new LinkedHashMap<>(SourceCodeRelationInferencePolicy.apply(
                metadata,
                SourceCodeRelationInferencePolicy.frameworkApiExact(
                        "Campo relacional Django ORM explícito '" + member.name() + "' mediante " + fieldCall.kind() + ".")));

        ParsedCodeMultiplicity sourceMultiplicity;
        ParsedCodeMultiplicity targetMultiplicity;
        boolean nullable = truthy(keyword(member.metadata(), "null"));
        boolean unique = truthy(keyword(member.metadata(), "unique"));
        switch (fieldCall.kind()) {
            case "ManyToManyField" -> {
                sourceMultiplicity = ParsedCodeMultiplicity.many();
                targetMultiplicity = ParsedCodeMultiplicity.many();
            }
            case "OneToOneField" -> {
                sourceMultiplicity = optionalOne();
                targetMultiplicity = nullable ? optionalOne() : ParsedCodeMultiplicity.one();
            }
            default -> {
                sourceMultiplicity = unique ? optionalOne() : ParsedCodeMultiplicity.many();
                targetMultiplicity = nullable ? optionalOne() : ParsedCodeMultiplicity.one();
            }
        }

        String relationId = source.id() + "#django:" + member.name() + ":" + fieldCall.kind() + ":" + target;
        String reason = metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_EVIDENCE,
                "Relación Django ORM explícita.");
        return Optional.of(new ParsedCodeRelation(
                relationId,
                source.id(),
                target,
                ParsedCodeRelationKind.ASSOCIATION,
                "Relación Django ORM declarada mediante " + fieldCall.kind() + ".",
                metadata,
                ParsedCodeTypeRef.fromRaw(target),
                List.of(new ParsedCodeRelationEvidence(
                        reason, member.id(), fieldCall.targetRaw(), member.sourceSpan(), ParsedCodeConfidence.HIGH, metadata)),
                sourceMultiplicity,
                targetMultiplicity,
                member.sourceSpan(),
                ParsedCodeConfidence.HIGH));
    }

    private static Optional<FieldCall> fieldCall(ParsedCodeType type, ParsedCodeMember member) {
        String call = member.metadata().getOrDefault("python.assignmentCall", "").strip();
        if (call.isBlank()) return Optional.empty();
        String resolved = resolveImportedSymbol(type.imports(), call);
        if (!resolved.startsWith(DJANGO_MODELS + ".")) return Optional.empty();
        String kind = simpleName(resolved);
        if (!RELATION_FIELDS.contains(kind) && !SCALAR_FIELDS.contains(kind)) return Optional.empty();
        String targetRaw = RELATION_FIELDS.contains(kind)
                ? firstNonBlank(keyword(member.metadata(), "to"), member.metadata().getOrDefault("python.assignmentCallArg.0", ""))
                : "";
        return Optional.of(new FieldCall(kind, targetRaw));
    }

    private static String resolveImportedSymbol(List<ParsedCodeImport> imports, String expression) {
        String value = normalizeSymbol(expression);
        if (value.isBlank()) return "";
        if (value.equals(DJANGO_MODELS) || value.startsWith(DJANGO_MODELS + ".")) return value;
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        for (ParsedCodeImport item : imports == null ? List.<ParsedCodeImport>of() : imports) {
            String qualified = normalizeSymbol(item.qualifiedName());
            if (qualified.isBlank()) continue;
            String alias = normalizeSymbol(item.alias());
            if (!alias.isBlank() && (value.equals(alias) || value.startsWith(alias + "."))) {
                candidates.add(qualified + value.substring(alias.length()));
                continue;
            }
            String local = simpleName(qualified);
            if (value.equals(local) || value.startsWith(local + ".")) {
                candidates.add(qualified + value.substring(local.length()));
            }
            if (value.equals(qualified) || value.startsWith(qualified + ".")) {
                candidates.add(value);
            }
        }
        return candidates.size() == 1 ? candidates.getFirst() : value;
    }

    private static Optional<ParsedCodeType> resolveProjectType(
            List<ParsedCodeType> types,
            ParsedCodeType source,
            String requested
    ) {
        String simple = simpleName(requested);
        List<ParsedCodeType> candidates = types.stream()
                .filter(type -> type.simpleName().equals(simple) || type.qualifiedName().equals(requested))
                .toList();
        if (candidates.size() == 1) return Optional.of(candidates.getFirst());
        return candidates.stream().filter(type -> type.moduleId().equals(source.moduleId())).findFirst();
    }

    private static String targetName(String raw, String sourceSimpleName) {
        String value = stripQuotes(raw);
        if (value.equalsIgnoreCase("self")) return sourceSimpleName;
        if (value.isBlank()) return "";
        String simple = simpleName(value);
        if (!simple.matches("[A-Za-z_][A-Za-z0-9_]*")) return "";
        if (!Character.isUpperCase(simple.charAt(0))) return "";
        if (simple.equals(simple.toUpperCase(Locale.ROOT))) return "";
        return simple;
    }

    private static void copyDjangoMetadata(Map<String, String> out, Map<String, String> source, String... keywords) {
        for (String keyword : keywords) copyKeyword(out, source, keyword);
    }

    private static void copyKeyword(Map<String, String> out, Map<String, String> source, String keyword) {
        String value = keyword(source, keyword);
        if (!value.isBlank()) out.put("django." + camel(keyword), stripQuotes(value));
    }

    private static String keyword(Map<String, String> metadata, String keyword) {
        return metadata.getOrDefault("python.assignmentCallKeyword." + keyword, "").strip();
    }

    private static String camel(String value) {
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (char c : value.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else if (upper) {
                out.append(Character.toUpperCase(c));
                upper = false;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static ParsedCodeMultiplicity optionalOne() {
        return new ParsedCodeMultiplicity("0", "1", "0..1");
    }

    private static boolean truthy(String value) {
        String normalized = stripQuotes(value).toLowerCase(Locale.ROOT);
        return normalized.equals("true") || normalized.equals("1") || normalized.equals("yes");
    }

    private static String firstNonBlank(String first, String second) {
        return first == null || first.isBlank() ? (second == null ? "" : second.strip()) : first.strip();
    }

    private static String stripQuotes(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.length() >= 2) {
            char first = normalized.charAt(0);
            char last = normalized.charAt(normalized.length() - 1);
            if ((first == '\'' && last == '\'') || (first == '"' && last == '"')) {
                return normalized.substring(1, normalized.length() - 1).strip();
            }
        }
        return normalized;
    }

    private static String normalizeSymbol(String value) {
        return stripQuotes(value).replace(" ", "");
    }

    private static String simpleName(String value) {
        String normalized = normalizeSymbol(value);
        int dot = normalized.lastIndexOf('.');
        return dot >= 0 ? normalized.substring(dot + 1) : normalized;
    }

    private record FieldCall(String kind, String targetRaw) {
        private FieldCall {
            kind = kind == null ? "" : kind.strip();
            targetRaw = targetRaw == null ? "" : targetRaw.strip();
        }
    }
}
