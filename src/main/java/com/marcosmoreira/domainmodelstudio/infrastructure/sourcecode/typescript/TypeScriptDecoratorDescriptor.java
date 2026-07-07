package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import java.util.Map;

/** Decorador TypeScript preservado con texto y argumentos simples auditables. */
record TypeScriptDecoratorDescriptor(
        String name,
        String rawText,
        Map<String, String> arguments,
        int nextTokenIndex
) {
    TypeScriptDecoratorDescriptor {
        name = normalize(name);
        rawText = normalize(rawText);
        arguments = Map.copyOf(arguments == null ? Map.of() : arguments);
        nextTokenIndex = Math.max(0, nextTokenIndex);
    }

    String annotationName() {
        return name.isBlank() ? "" : "@" + name;
    }

    String simpleName() {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1) : name;
    }

    ParsedCodeAnnotation toAnnotation() {
        return new ParsedCodeAnnotation(name, arguments, rawText, ParsedCodeSourceSpan.none());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
