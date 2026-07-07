package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Resolvedor neutral de referencias de tipo para relaciones código → UML.
 *
 * <p>No depende de Java, TypeScript ni Python. Usa evidencia neutral: nombre solicitado,
 * paquete/módulo de origen, imports explícitos, imports wildcard y unicidad dentro del proyecto.
 * Cuando la referencia queda ambigua, no apunta a un tipo arbitrario.</p>
 */
public final class ParsedCodeTypeResolver {

    public ParsedCodeTypeResolution resolve(ParsedCodeType sourceType, ParsedCodeRelation relation,
                                            Collection<ParsedCodeType> projectTypes) {
        if (sourceType == null || relation == null) {
            return ParsedCodeTypeResolution.unresolved("", "", ParsedCodeTypeRef.unknown(),
                    "invalid-input", "No se pudo resolver una relación sin tipo origen o relación.");
        }
        Map<String, ParsedCodeType> byId = typesById(projectTypes);
        String preResolvedId = normalize(relation.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        if (!preResolvedId.isBlank() && byId.containsKey(preResolvedId)) {
            String priorStrategy = normalize(relation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY));
            String priorReason = normalize(relation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_REASON));
            return ParsedCodeTypeResolution.resolved(sourceType.id(), relation.targetTypeName(), relation.targetTypeRef(),
                    byId.get(preResolvedId), priorStrategy.isBlank() ? "pre-resolved-metadata" : priorStrategy,
                    priorReason.isBlank() ? "La relación ya traía targetTypeId desde una política previa." : priorReason);
        }
        return resolve(sourceType, relation.targetTypeName(), relation.targetTypeRef(), projectTypes);
    }

    public ParsedCodeTypeResolution resolve(ParsedCodeType sourceType, String targetName,
                                            Collection<ParsedCodeType> projectTypes) {
        return resolve(sourceType, targetName, ParsedCodeTypeRef.fromRaw(targetName), projectTypes);
    }

    public ParsedCodeTypeResolution resolve(ParsedCodeType sourceType, String targetName, ParsedCodeTypeRef targetTypeRef,
                                            Collection<ParsedCodeType> projectTypes) {
        if (sourceType == null) {
            return ParsedCodeTypeResolution.unresolved("", normalize(targetName), targetTypeRef,
                    "invalid-input", "No se pudo resolver sin tipo origen.");
        }
        ParsedCodeTypeRef ref = targetTypeRef == null ? ParsedCodeTypeRef.fromRaw(targetName) : targetTypeRef;
        String requested = requestedName(targetName, ref);
        if (requested.isBlank()) {
            return ParsedCodeTypeResolution.unresolved(sourceType.id(), "", ref,
                    "blank-target", "La referencia de tipo estaba vacía.");
        }
        List<ParsedCodeType> types = List.copyOf(projectTypes == null ? List.of() : projectTypes);
        ResolutionIndex index = new ResolutionIndex(types);

        Optional<ParsedCodeTypeResolution> exact = exactQualified(sourceType, requested, ref, index);
        if (exact.isPresent()) {
            return exact.get();
        }

        Optional<ImportMatch> aliasedQualified = qualifiedAliasImport(sourceType, requested);
        if (aliasedQualified.isPresent()) {
            ImportMatch match = aliasedQualified.get();
            List<ParsedCodeType> candidates = index.byQualifiedName(match.qualifiedName());
            if (!candidates.isEmpty()) {
                return resolutionFromCandidates(sourceType, requested, ref, candidates, "qualified-import-alias",
                        "Resuelto expandiendo alias/binding de módulo: " + match.alias()
                                + " -> " + match.qualifiedName());
            }
            if (!match.relativeModuleSpecifier()) {
                return ParsedCodeTypeResolution.external(sourceType.id(), requested, ref,
                        "qualified-import-alias-external",
                        "El alias de módulo apunta fuera del proyecto parseado: " + match.qualifiedName());
            }
        }

        Optional<ImportMatch> directImport = directImport(sourceType, requested);
        if (directImport.isPresent()) {
            ImportMatch match = directImport.get();
            List<ParsedCodeType> candidates = index.byQualifiedName(match.qualifiedName());
            if (!candidates.isEmpty()) {
                return resolutionFromCandidates(sourceType, requested, ref, candidates, "explicit-import",
                        "Resuelto mediante import explícito: " + match.qualifiedName());
            }
            // Los imports relativos de TypeScript/JavaScript son especificadores de módulo, no
            // nombres calificados de tipo. El extractor fallback conserva deliberadamente el
            // texto './foo' o '../foo'; declararlo externo aquí impediría probar evidencia más
            // fuerte del mismo módulo/raíz. Python Tanda 038 ya canonicaliza sus imports relativos.
            if (!match.relativeModuleSpecifier()) {
                return ParsedCodeTypeResolution.external(sourceType.id(), requested, ref, "explicit-import-external",
                        "El import explícito apunta fuera del proyecto parseado: " + match.qualifiedName());
            }
        }

        Optional<ParsedCodeTypeResolution> samePackage = samePackageOrModule(sourceType, requested, ref, index);
        if (samePackage.isPresent()) {
            return samePackage.get();
        }

        Optional<ParsedCodeTypeResolution> wildcard = wildcardImports(sourceType, requested, ref, index);
        if (wildcard.isPresent()) {
            return wildcard.get();
        }

        Optional<ParsedCodeTypeResolution> sameRootSimple = simpleNameWithinSameRoot(sourceType, requested, ref, index);
        if (sameRootSimple.isPresent()) {
            return sameRootSimple.get();
        }

        Optional<ParsedCodeTypeResolution> projectUnique = uniqueSimpleNameInProject(sourceType, requested, ref, index);
        if (projectUnique.isPresent()) {
            return projectUnique.get();
        }

        return ParsedCodeTypeResolution.unresolved(sourceType.id(), requested, ref, "not-found",
                "No existe un tipo interno compatible con la referencia.");
    }

    private Optional<ParsedCodeTypeResolution> exactQualified(ParsedCodeType sourceType, String requested,
                                                             ParsedCodeTypeRef ref, ResolutionIndex index) {
        if (!looksQualified(requested)) {
            return Optional.empty();
        }
        List<ParsedCodeType> sameRoot = index.byQualifiedName(requested).stream()
                .filter(type -> type.sourceRootId().equals(sourceType.sourceRootId()))
                .toList();
        if (!sameRoot.isEmpty()) {
            return Optional.of(resolutionFromCandidates(sourceType, requested, ref, sameRoot, "qualified-name-same-root",
                    "Resuelto por nombre calificado dentro de la misma raíz.") );
        }
        List<ParsedCodeType> all = index.byQualifiedName(requested);
        if (!all.isEmpty()) {
            return Optional.of(resolutionFromCandidates(sourceType, requested, ref, all, "qualified-name-project",
                    "Resuelto por nombre calificado dentro del proyecto.") );
        }
        return Optional.empty();
    }

    private Optional<ParsedCodeTypeResolution> samePackageOrModule(ParsedCodeType sourceType, String requested,
                                                                   ParsedCodeTypeRef ref, ResolutionIndex index) {
        String packageName = normalize(sourceType.packageName());
        if (!packageName.isBlank()) {
            List<ParsedCodeType> candidates = index.byQualifiedName(packageName + "." + simpleName(requested));
            if (!candidates.isEmpty()) {
                return Optional.of(resolutionFromCandidates(sourceType, requested, ref, candidates,
                        "same-package", "Resuelto por paquete de origen."));
            }
        }
        String modulePrefix = modulePrefix(sourceType.qualifiedName(), sourceType.simpleName());
        if (!modulePrefix.isBlank()) {
            List<ParsedCodeType> candidates = index.byQualifiedName(modulePrefix + "." + simpleName(requested));
            if (!candidates.isEmpty()) {
                return Optional.of(resolutionFromCandidates(sourceType, requested, ref, candidates,
                        "same-module", "Resuelto por módulo/ruta de origen."));
            }
        }
        return Optional.empty();
    }

    private Optional<ParsedCodeTypeResolution> wildcardImports(ParsedCodeType sourceType, String requested,
                                                               ParsedCodeTypeRef ref, ResolutionIndex index) {
        List<ParsedCodeType> candidates = new ArrayList<>();
        for (ParsedCodeImport parsedImport : sourceType.imports()) {
            if (!parsedImport.wildcard()) {
                continue;
            }
            String qualifiedPrefix = normalize(parsedImport.qualifiedName());
            if (qualifiedPrefix.endsWith(".*")) {
                qualifiedPrefix = qualifiedPrefix.substring(0, qualifiedPrefix.length() - 2);
            }
            if (qualifiedPrefix.isBlank()) {
                continue;
            }
            candidates.addAll(index.byQualifiedName(qualifiedPrefix + "." + simpleName(requested)));
        }
        candidates = distinct(candidates);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(resolutionFromCandidates(sourceType, requested, ref, candidates, "wildcard-import",
                "Resuelto mediante import wildcard.") );
    }

    private Optional<ParsedCodeTypeResolution> simpleNameWithinSameRoot(ParsedCodeType sourceType, String requested,
                                                                        ParsedCodeTypeRef ref, ResolutionIndex index) {
        String simple = simpleName(requested);
        List<ParsedCodeType> sameRoot = index.bySimpleName(simple).stream()
                .filter(type -> type.sourceRootId().equals(sourceType.sourceRootId()))
                .toList();
        if (sameRoot.isEmpty()) {
            return Optional.empty();
        }
        List<ParsedCodeType> sameModule = sameRoot.stream()
                .filter(type -> !type.moduleId().isBlank() && type.moduleId().equals(sourceType.moduleId()))
                .toList();
        if (sameModule.size() == 1) {
            return Optional.of(ParsedCodeTypeResolution.resolved(sourceType.id(), requested, ref, sameModule.getFirst(),
                    "same-module-simple-name", "Resuelto por nombre simple dentro del mismo módulo."));
        }
        return Optional.of(resolutionFromCandidates(sourceType, requested, ref, sameRoot, "same-root-simple-name",
                sameRoot.size() == 1
                        ? "Resuelto por nombre simple único dentro de la misma raíz."
                        : "Nombre simple ambiguo dentro de la misma raíz."));
    }

    private Optional<ParsedCodeTypeResolution> uniqueSimpleNameInProject(ParsedCodeType sourceType, String requested,
                                                                         ParsedCodeTypeRef ref, ResolutionIndex index) {
        List<ParsedCodeType> candidates = index.bySimpleName(simpleName(requested));
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(resolutionFromCandidates(sourceType, requested, ref, candidates, "project-simple-name",
                candidates.size() == 1
                        ? "Resuelto por nombre simple único en el proyecto."
                        : "Nombre simple ambiguo en el proyecto."));
    }

    private ParsedCodeTypeResolution resolutionFromCandidates(ParsedCodeType sourceType, String requested,
                                                              ParsedCodeTypeRef ref, List<ParsedCodeType> candidates,
                                                              String strategy, String reason) {
        List<ParsedCodeType> distinct = distinct(candidates);
        if (distinct.size() == 1) {
            return ParsedCodeTypeResolution.resolved(sourceType.id(), requested, ref, distinct.getFirst(), strategy, reason);
        }
        return ParsedCodeTypeResolution.ambiguous(sourceType.id(), requested, ref, distinct, strategy, reason);
    }

    private Optional<ImportMatch> qualifiedAliasImport(ParsedCodeType sourceType, String requested) {
        String normalizedRequested = normalize(requested);
        int dot = normalizedRequested.indexOf('.');
        if (dot <= 0 || dot >= normalizedRequested.length() - 1) {
            return Optional.empty();
        }
        String binding = normalizedRequested.substring(0, dot);
        String tail = normalizedRequested.substring(dot + 1);
        for (ParsedCodeImport parsedImport : sourceType.imports()) {
            if (parsedImport.wildcard()) {
                continue;
            }
            String alias = normalize(parsedImport.alias());
            String qualifiedName = normalize(parsedImport.qualifiedName());
            if (alias.isBlank() || qualifiedName.isBlank() || !alias.equals(binding)) {
                continue;
            }
            return Optional.of(new ImportMatch(
                    qualifiedName + "." + tail,
                    alias,
                    isRelativeModuleImport(parsedImport)));
        }
        return Optional.empty();
    }

    private Optional<ImportMatch> directImport(ParsedCodeType sourceType, String requested) {
        String simple = simpleName(requested);
        for (ParsedCodeImport parsedImport : sourceType.imports()) {
            if (parsedImport.wildcard()) {
                continue;
            }
            String alias = normalize(parsedImport.alias());
            String qualifiedName = normalize(parsedImport.qualifiedName());
            String qualifiedSimpleName = simpleName(qualifiedName);
            if (!alias.isBlank() && alias.equals(simple)) {
                return Optional.of(new ImportMatch(qualifiedName, alias, isRelativeModuleImport(parsedImport)));
            }
            if (!qualifiedName.isBlank() && (qualifiedName.equals(requested) || qualifiedSimpleName.equals(simple))) {
                return Optional.of(new ImportMatch(qualifiedName, alias, isRelativeModuleImport(parsedImport)));
            }
        }
        return Optional.empty();
    }

    private String requestedName(String targetName, ParsedCodeTypeRef ref) {
        String explicit = normalize(targetName);
        if (ref != null) {
            String qualified = simpleNameIfPrimitiveDecorated(ref.qualifiedName());
            // Parsers como Python conservan en typeRef la referencia escrita completa
            // (p. ej. models.User) aunque targetTypeName sea el simple User. Preferir
            // esa evidencia evita perder aliases de módulo antes de resolver.
            if (!qualified.isBlank() && looksQualified(qualified)
                    && (explicit.isBlank() || simpleName(qualified).equals(simpleName(explicit)))) {
                return qualified;
            }
        }
        if (!explicit.isBlank()) {
            return simpleNameIfPrimitiveDecorated(explicit);
        }
        if (ref != null) {
            if (!ref.qualifiedName().isBlank()) {
                return simpleNameIfPrimitiveDecorated(ref.qualifiedName());
            }
            if (!ref.simpleName().isBlank()) {
                return ref.simpleName();
            }
            return simpleNameIfPrimitiveDecorated(ref.rawText());
        }
        return "";
    }

    private String simpleNameIfPrimitiveDecorated(String value) {
        return ParsedCodeTypeRef.fromRaw(value).qualifiedName();
    }

    private boolean isRelativeModuleImport(ParsedCodeImport parsedImport) {
        if (parsedImport == null) {
            return false;
        }
        String raw = normalize(parsedImport.rawName()).replace('\\', '/');
        return raw.startsWith(".")
                || raw.contains("from './") || raw.contains("from \"./")
                || raw.contains("from '../") || raw.contains("from \"../")
                || raw.startsWith("import './") || raw.startsWith("import \"./")
                || raw.startsWith("import '../") || raw.startsWith("import \"../");
    }

    private boolean looksQualified(String value) {
        String normalized = normalize(value);
        return normalized.contains(".") || normalized.contains("$");
    }

    private String modulePrefix(String qualifiedName, String simpleName) {
        String qualified = normalize(qualifiedName);
        String simple = normalize(simpleName);
        if (qualified.isBlank() || simple.isBlank() || !qualified.endsWith(simple)) {
            return "";
        }
        String prefix = qualified.substring(0, qualified.length() - simple.length());
        return prefix.endsWith(".") ? prefix.substring(0, prefix.length() - 1) : prefix;
    }

    private String simpleName(String value) {
        String normalized = normalize(value);
        int dot = normalized.lastIndexOf('.');
        int dollar = normalized.lastIndexOf('$');
        int index = Math.max(dot, dollar);
        return index >= 0 ? normalized.substring(index + 1) : normalized;
    }

    private List<ParsedCodeType> distinct(List<ParsedCodeType> types) {
        Map<String, ParsedCodeType> out = new LinkedHashMap<>();
        for (ParsedCodeType type : types == null ? List.<ParsedCodeType>of() : types) {
            out.putIfAbsent(type.id(), type);
        }
        return List.copyOf(out.values());
    }

    private Map<String, ParsedCodeType> typesById(Collection<ParsedCodeType> types) {
        Map<String, ParsedCodeType> out = new LinkedHashMap<>();
        for (ParsedCodeType type : types == null ? List.<ParsedCodeType>of() : types) {
            out.putIfAbsent(type.id(), type);
        }
        return out;
    }

    private String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record ImportMatch(String qualifiedName, String alias, boolean relativeModuleSpecifier) {
    }

    private final class ResolutionIndex {
        private final Map<String, List<ParsedCodeType>> byQualifiedName = new LinkedHashMap<>();
        private final Map<String, List<ParsedCodeType>> bySimpleName = new LinkedHashMap<>();

        private ResolutionIndex(List<ParsedCodeType> types) {
            for (ParsedCodeType type : types == null ? List.<ParsedCodeType>of() : types) {
                add(byQualifiedName, type.qualifiedName(), type);
                add(bySimpleName, type.simpleName(), type);
            }
        }

        private List<ParsedCodeType> byQualifiedName(String qualifiedName) {
            return byQualifiedName.getOrDefault(normalize(qualifiedName), List.of());
        }

        private List<ParsedCodeType> bySimpleName(String simpleName) {
            return bySimpleName.getOrDefault(normalize(simpleName), List.of());
        }

        private void add(Map<String, List<ParsedCodeType>> map, String key, ParsedCodeType type) {
            String normalized = normalize(key);
            if (normalized.isBlank()) {
                return;
            }
            map.computeIfAbsent(normalized, ignored -> new ArrayList<>()).add(type);
        }
    }
}
