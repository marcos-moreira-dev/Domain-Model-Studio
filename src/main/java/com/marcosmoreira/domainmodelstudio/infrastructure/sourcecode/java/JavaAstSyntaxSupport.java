package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMultiplicity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationSemanticPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRef;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeVisibility;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.lang.model.element.Modifier;

abstract class JavaAstSyntaxSupport {
    protected String qualifiedName(String packageName, String outerQualifiedName, String simpleName) {
        if (!outerQualifiedName.isBlank()) {
            return outerQualifiedName + "$" + simpleName;
        }
        return packageName.isBlank() ? simpleName : packageName + "." + simpleName;
    }

    protected String methodSignature(String displayName, MethodTree tree) {
        String params = tree.getParameters().stream()
                .map(parameter -> parameter.getType() + " " + parameter.getName())
                .reduce((left, right) -> left + ", " + right)
                .orElse("");
        return displayName + "(" + params + ")";
    }

    protected String fieldSignature(String name, String type) {
        return type.isBlank() ? name : type + " " + name;
    }


    protected String parameterTypes(MethodTree tree) {
        return tree.getParameters().stream()
                .map(parameter -> parameter.getType() == null ? "" : parameter.getType().toString())
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "," + right)
                .orElse("");
    }

    protected String parameterNames(MethodTree tree) {
        return tree.getParameters().stream()
                .map(parameter -> parameter.getName().toString())
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + "," + right)
                .orElse("");
    }


    protected List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return splitTopLevel(csv, ',').stream()
                .map(String::strip)
                .filter(value -> !value.isBlank())
                .toList();
    }

    protected Map<String, String> parseAnnotationArguments(String inside) {
        Map<String, String> out = new LinkedHashMap<>();
        List<String> parts = splitTopLevel(inside, ',');
        for (String part : parts) {
            String normalized = part.strip();
            if (normalized.isBlank()) {
                continue;
            }
            int equals = topLevelEquals(normalized);
            if (equals < 0) {
                out.put("value", stripAnnotationValue(normalized));
            } else {
                String key = normalized.substring(0, equals).strip();
                String value = normalized.substring(equals + 1).strip();
                out.put(key, stripAnnotationValue(value));
            }
        }
        return out;
    }

    protected int topLevelEquals(String value) {
        int depthParen = 0;
        int depthBrace = 0;
        boolean inString = false;
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (inString) {
                if (current == quote && (index == 0 || value.charAt(index - 1) != '\\')) {
                    inString = false;
                }
                continue;
            }
            if (current == '\'' || current == '"') {
                inString = true;
                quote = current;
            } else if (current == '(') {
                depthParen++;
            } else if (current == ')') {
                depthParen--;
            } else if (current == '{') {
                depthBrace++;
            } else if (current == '}') {
                depthBrace--;
            } else if (current == '=' && depthParen == 0 && depthBrace == 0) {
                return index;
            }
        }
        return -1;
    }

    protected List<String> splitTopLevel(String value, char delimiter) {
        List<String> parts = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return parts;
        }
        int depthAngle = 0;
        int depthParen = 0;
        int depthBrace = 0;
        boolean inString = false;
        char quote = 0;
        int start = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (inString) {
                if (current == quote && (index == 0 || value.charAt(index - 1) != '\\')) {
                    inString = false;
                }
                continue;
            }
            if (current == '\'' || current == '"') {
                inString = true;
                quote = current;
            } else if (current == '<') {
                depthAngle++;
            } else if (current == '>') {
                depthAngle--;
            } else if (current == '(') {
                depthParen++;
            } else if (current == ')') {
                depthParen--;
            } else if (current == '{') {
                depthBrace++;
            } else if (current == '}') {
                depthBrace--;
            } else if (current == delimiter && depthAngle == 0 && depthParen == 0 && depthBrace == 0) {
                parts.add(value.substring(start, index));
                start = index + 1;
            }
        }
        parts.add(value.substring(start));
        return parts;
    }

    protected String betweenOuterParentheses(String value) {
        String normalized = value == null ? "" : value.strip();
        if (!normalized.startsWith("(")) {
            return normalized;
        }
        int depth = 0;
        for (int index = 0; index < normalized.length(); index++) {
            char current = normalized.charAt(index);
            if (current == '(') {
                depth++;
            } else if (current == ')') {
                depth--;
                if (depth == 0) {
                    return normalized.substring(1, index);
                }
            }
        }
        return normalized.substring(1);
    }

    protected String stripAnnotationValue(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.startsWith("{") && normalized.endsWith("}")) {
            normalized = normalized.substring(1, normalized.length() - 1).strip();
        }
        if ((normalized.startsWith("\"") && normalized.endsWith("\""))
                || (normalized.startsWith("'") && normalized.endsWith("'"))) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        return normalized;
    }

    protected String firstArrayValue(String value) {
        if (value == null) {
            return "";
        }
        String normalized = stripAnnotationValue(value);
        List<String> parts = splitTopLevel(normalized, ',');
        return parts.isEmpty() ? normalized : stripAnnotationValue(parts.getFirst());
    }

    protected String normalizePath(String path) {
        String normalized = path == null ? "" : path.strip();
        if (normalized.isBlank()) {
            return "";
        }
        return normalized.startsWith("/") ? normalized : "/" + normalized;
    }

    protected String joinPaths(String base, String path) {
        String left = normalizePath(base);
        String right = normalizePath(path);
        if (left.isBlank()) {
            return right.isBlank() ? "/" : right;
        }
        if (right.isBlank() || right.equals("/")) {
            return left;
        }
        return (left + "/" + right).replaceAll("/++", "/");
    }

    protected String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }


    protected Map<String, String> with(Map<String, String> metadata, String key, String value) {
        Map<String, String> out = new LinkedHashMap<>(metadata == null ? Map.of() : metadata);
        out.put(key, value);
        return out;
    }
}
