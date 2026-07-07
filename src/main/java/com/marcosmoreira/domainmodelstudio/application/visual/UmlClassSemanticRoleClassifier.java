package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import java.util.Locale;

/**
 * Clasifica familias visuales con evidencia conservadora.
 *
 * <p>La clasificación no altera el modelo UML ni afirma arquitectura real: cuando la metadata
 * no es suficiente devuelve {@link UmlClassSemanticRole#UNKNOWN}.</p>
 */
final class UmlClassSemanticRoleClassifier {

    UmlClassSemanticRole classify(UmlClassNode node) {
        if (node == null) return UmlClassSemanticRole.UNKNOWN;
        UmlClassSemanticRole explicit = fromKind(node.kind());
        if (explicit != null) return explicit;

        String name = normalize(node.displayName());
        String packageName = normalize(node.packageName());
        String evidence = normalize(node.responsibility() + " " + node.description() + " " + node.notes());
        String combined = name + " " + packageName + " " + evidence;

        if (containsAny(name, "controller", "resource", "endpoint")) return UmlClassSemanticRole.CONTROLLER;
        if (containsAny(name, "repository", "dao")) return UmlClassSemanticRole.REPOSITORY;
        if (containsAny(name, "service", "usecase", "interactor", "handler")) return UmlClassSemanticRole.SERVICE;
        if (containsAny(name, "dto", "request", "response", "command", "query")) return UmlClassSemanticRole.DTO;
        if (containsAny(name, "mapper", "assembler", "converter")) return UmlClassSemanticRole.MAPPER;
        if (containsAny(name, "base", "abstract")) return UmlClassSemanticRole.BASE;

        if (containsSegment(packageName, "controller", "web", "rest", "api")) {
            return UmlClassSemanticRole.CONTROLLER;
        }
        if (containsSegment(packageName, "repository", "repositories", "dao")) {
            return UmlClassSemanticRole.REPOSITORY;
        }
        if (containsSegment(packageName, "service", "services", "usecase", "application")) {
            return UmlClassSemanticRole.APPLICATION;
        }
        if (containsSegment(packageName, "dto", "contract", "contracts", "command", "query")) {
            return UmlClassSemanticRole.DTO;
        }
        if (containsSegment(packageName, "mapper", "mapping")) return UmlClassSemanticRole.MAPPER;
        if (containsSegment(packageName, "domain", "entity", "entities", "model", "aggregate")) {
            return UmlClassSemanticRole.DOMAIN;
        }
        if (containsSegment(packageName, "infrastructure", "infra", "adapter", "adapters", "persistence", "config")) {
            return UmlClassSemanticRole.INFRASTRUCTURE;
        }
        if (containsAny(combined, "domain entity", "aggregate root", "value object")) {
            return UmlClassSemanticRole.DOMAIN;
        }
        return UmlClassSemanticRole.UNKNOWN;
    }

    private static UmlClassSemanticRole fromKind(UmlClassKind kind) {
        if (kind == null) return null;
        return switch (kind) {
            case INTERFACE -> UmlClassSemanticRole.CONTRACT;
            case ABSTRACT_CLASS -> UmlClassSemanticRole.BASE;
            case CONTROLLER -> UmlClassSemanticRole.CONTROLLER;
            case SERVICE -> UmlClassSemanticRole.SERVICE;
            case REPOSITORY -> UmlClassSemanticRole.REPOSITORY;
            case DTO -> UmlClassSemanticRole.DTO;
            case COMPONENT -> UmlClassSemanticRole.COMPONENT;
            default -> null;
        };
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) return true;
        }
        return false;
    }

    private static boolean containsSegment(String text, String... segments) {
        String padded = "." + text.replace('/', '.').replace('\\', '.') + ".";
        for (String segment : segments) {
            if (padded.contains("." + segment + ".")) return true;
        }
        return false;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }
}
