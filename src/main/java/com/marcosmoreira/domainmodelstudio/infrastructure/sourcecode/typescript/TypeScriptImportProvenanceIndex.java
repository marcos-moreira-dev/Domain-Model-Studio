package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Índice conservador de procedencia de símbolos importados para semántica de frameworks TypeScript. */
final class TypeScriptImportProvenanceIndex {
    private static final Pattern FROM_MODULE = Pattern.compile("\\bfrom\\s+['\\\"]([^'\\\"]+)['\\\"]");
    private static final Pattern SIDE_EFFECT_MODULE = Pattern.compile("\\bimport\\s+['\\\"]([^'\\\"]+)['\\\"]");

    private final Map<String, ImportedSymbol> symbols;
    private final Map<String, String> namespaceModules;

    private TypeScriptImportProvenanceIndex(Map<String, ImportedSymbol> symbols, Map<String, String> namespaceModules) {
        this.symbols = Map.copyOf(symbols);
        this.namespaceModules = Map.copyOf(namespaceModules);
    }

    static TypeScriptImportProvenanceIndex from(List<ParsedCodeImport> imports) {
        Map<String, ImportedSymbol> symbols = new LinkedHashMap<>();
        Map<String, String> namespaces = new LinkedHashMap<>();
        for (ParsedCodeImport importEntry : imports == null ? List.<ParsedCodeImport>of() : imports) {
            String module = moduleSpecifier(importEntry);
            if (module.isBlank()) {
                continue;
            }
            if (importEntry.wildcard() && !importEntry.alias().isBlank()) {
                namespaces.putIfAbsent(importEntry.alias(), module);
                continue;
            }
            String localName = localName(importEntry);
            String importedName = importedName(importEntry);
            if (!localName.isBlank() && !importedName.isBlank()) {
                symbols.putIfAbsent(localName, new ImportedSymbol(module, importedName));
            }
        }
        return new TypeScriptImportProvenanceIndex(symbols, namespaces);
    }

    Optional<DecoratorOrigin> resolveDecorator(String decoratorName) {
        String normalized = decoratorName == null ? "" : decoratorName.strip();
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        int dot = normalized.indexOf('.');
        if (dot > 0) {
            String namespace = normalized.substring(0, dot);
            String importedName = normalized.substring(normalized.lastIndexOf('.') + 1);
            String module = namespaceModules.get(namespace);
            return module == null ? Optional.empty() : Optional.of(new DecoratorOrigin(module, importedName));
        }
        ImportedSymbol symbol = symbols.get(normalized);
        return symbol == null ? Optional.empty() : Optional.of(new DecoratorOrigin(symbol.module(), symbol.importedName()));
    }

    Optional<String> moduleForDecorator(String decoratorName) {
        return resolveDecorator(decoratorName).map(DecoratorOrigin::module);
    }

    private static String localName(ParsedCodeImport importEntry) {
        if (!importEntry.alias().isBlank()) {
            return importEntry.alias();
        }
        return importedName(importEntry);
    }

    private static String importedName(ParsedCodeImport importEntry) {
        String qualified = importEntry.qualifiedName();
        int dot = Math.max(qualified.lastIndexOf('.'), qualified.lastIndexOf('/'));
        return dot >= 0 ? qualified.substring(dot + 1) : qualified;
    }

    private static String moduleSpecifier(ParsedCodeImport importEntry) {
        String raw = importEntry.rawName();
        Matcher from = FROM_MODULE.matcher(raw);
        if (from.find()) {
            return from.group(1).strip();
        }
        Matcher sideEffect = SIDE_EFFECT_MODULE.matcher(raw);
        if (sideEffect.find()) {
            return sideEffect.group(1).strip();
        }
        String qualified = importEntry.qualifiedName();
        if (qualified.startsWith("@angular/core")) {
            return "@angular/core";
        }
        if (qualified.startsWith("angular.core")) {
            return "@angular/core";
        }
        return "";
    }

    record DecoratorOrigin(String module, String importedName) {
        DecoratorOrigin {
            module = module == null ? "" : module.strip();
            importedName = importedName == null ? "" : importedName.strip();
        }
    }

    private record ImportedSymbol(String module, String importedName) {
    }
}
