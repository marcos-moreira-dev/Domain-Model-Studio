package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import java.util.List;
import java.util.Map;

/** Consultas pequeñas y neutrales sobre anotaciones Java ya extraídas del AST. */
final class JavaAnnotationSupport {
    private JavaAnnotationSupport() {
    }

    static boolean has(List<ParsedCodeAnnotation> annotations, String name) {
        return annotations != null && annotations.stream().anyMatch(annotation -> annotation.matches(name));
    }

    static boolean hasAny(List<ParsedCodeAnnotation> annotations, String... names) {
        for (String name : names) {
            if (has(annotations, name)) {
                return true;
            }
        }
        return false;
    }

    static Map<String, String> args(List<ParsedCodeAnnotation> annotations, String name) {
        if (annotations == null) {
            return Map.of();
        }
        return annotations.stream()
                .filter(annotation -> annotation.matches(name))
                .findFirst()
                .map(ParsedCodeAnnotation::arguments)
                .orElse(Map.of());
    }

    static String simpleName(String name) {
        String value = name == null ? "" : name.strip();
        int dot = value.lastIndexOf('.');
        return dot >= 0 ? value.substring(dot + 1) : value;
    }
}
