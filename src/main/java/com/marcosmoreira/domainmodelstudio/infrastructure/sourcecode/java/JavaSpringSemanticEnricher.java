package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMemberKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Enriquece el modelo Java con semántica Spring explícita, sin sustituir al AST del lenguaje. */
final class JavaSpringSemanticEnricher {

    List<String> stereotypes(List<ParsedCodeAnnotation> annotations) {
        List<String> out = new ArrayList<>();
        if (JavaAnnotationSupport.has(annotations, "RestController")) {
            out.add("spring:rest-controller");
        } else if (JavaAnnotationSupport.has(annotations, "Controller")) {
            out.add("spring:controller");
        }
        if (JavaAnnotationSupport.has(annotations, "Service")) {
            out.add("spring:service");
        }
        if (JavaAnnotationSupport.has(annotations, "Repository")) {
            out.add("spring:repository");
        }
        if (JavaAnnotationSupport.has(annotations, "Component")) {
            out.add("spring:component");
        }
        return List.copyOf(out);
    }

    List<ParsedCodeFrameworkFacet> facets(List<ParsedCodeAnnotation> annotations, List<ParsedCodeMember> members) {
        List<ParsedCodeFrameworkFacet> out = new ArrayList<>();
        primaryFacet(annotations).ifPresent(out::add);
        for (String endpoint : endpointLabels(annotations, members)) {
            String[] parts = endpoint.split(" ", 2);
            Map<String, String> attributes = new LinkedHashMap<>();
            attributes.put(ParsedCodeMetadataKeys.API_HTTP_METHOD, parts.length > 0 ? parts[0] : "ANY");
            attributes.put(ParsedCodeMetadataKeys.API_PATH, parts.length > 1 ? parts[1] : endpoint);
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "ANNOTATION");
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED");
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "spring-web-endpoints");
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.SPRING_CORE_WEB);
            attributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
            out.add(new ParsedCodeFrameworkFacet("spring", "endpoint", attributes,
                    ParsedCodeSourceSpan.none(), ParsedCodeConfidence.MEDIUM));
        }
        return List.copyOf(out);
    }

    void enrichMethodMetadata(List<ParsedCodeAnnotation> annotations, Map<String, String> metadata) {
        endpoint(annotations, List.of()).ifPresent(value -> {
            metadata.put(ParsedCodeMetadataKeys.API_HTTP_METHOD, value.httpMethod());
            metadata.put(ParsedCodeMetadataKeys.API_PATH, value.path());
            metadata.put("springMappingAnnotation", value.annotationName());
        });
    }

    List<String> endpointLabels(List<ParsedCodeAnnotation> typeAnnotations, List<ParsedCodeMember> members) {
        List<String> basePaths = basePaths(typeAnnotations);
        List<String> endpoints = new ArrayList<>();
        for (ParsedCodeMember member : members) {
            if (member.kind() == ParsedCodeMemberKind.METHOD) {
                endpoint(member.annotationDetails(), basePaths)
                        .ifPresent(value -> endpoints.add(value.httpMethod() + " " + value.path()));
            }
        }
        return endpoints.stream().distinct().toList();
    }

    boolean detected(List<ParsedCodeAnnotation> annotations) {
        return JavaAnnotationSupport.hasAny(annotations, "RestController", "Controller", "Service", "Repository",
                "Component", "RequestMapping", "GetMapping", "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping");
    }

    private Optional<ParsedCodeFrameworkFacet> primaryFacet(List<ParsedCodeAnnotation> annotations) {
        for (String[] candidate : List.of(
                new String[]{"RestController", "rest-controller"},
                new String[]{"Controller", "controller"},
                new String[]{"Service", "service"},
                new String[]{"Repository", "repository"},
                new String[]{"Component", "component"})) {
            if (JavaAnnotationSupport.has(annotations, candidate[0])) {
                Map<String, String> attributes = new LinkedHashMap<>(JavaAnnotationSupport.args(annotations, candidate[0]));
                attributes.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, "ANNOTATION");
                attributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL, "STRUCTURAL_SEMANTICS_SUPPORTED");
                attributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "spring-core-stereotypes");
                attributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.SPRING_CORE_WEB);
                attributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
                return Optional.of(new ParsedCodeFrameworkFacet("spring", candidate[1],
                        attributes,
                        ParsedCodeSourceSpan.none(), ParsedCodeConfidence.HIGH));
            }
        }
        return Optional.empty();
    }

    private Optional<Endpoint> endpoint(List<ParsedCodeAnnotation> annotations, List<String> basePaths) {
        for (ParsedCodeAnnotation annotation : annotations) {
            String simpleName = JavaAnnotationSupport.simpleName(annotation.name());
            String method = switch (simpleName) {
                case "GetMapping" -> "GET";
                case "PostMapping" -> "POST";
                case "PutMapping" -> "PUT";
                case "DeleteMapping" -> "DELETE";
                case "PatchMapping" -> "PATCH";
                case "RequestMapping" -> requestMethod(annotation.arguments());
                default -> "";
            };
            if (!method.isBlank()) {
                String base = basePaths.isEmpty() ? "" : basePaths.getFirst();
                return Optional.of(new Endpoint(method, joinPaths(base, path(annotation.arguments())), simpleName));
            }
        }
        return Optional.empty();
    }

    private List<String> basePaths(List<ParsedCodeAnnotation> annotations) {
        for (ParsedCodeAnnotation annotation : annotations) {
            if (annotation.matches("RequestMapping")) {
                String path = path(annotation.arguments());
                if (!path.isBlank()) {
                    return List.of(path);
                }
            }
        }
        return List.of();
    }

    private String path(Map<String, String> arguments) {
        String value = firstNonBlank(arguments.get("path"), arguments.get("value"), arguments.get(""));
        return value == null || value.isBlank() ? "" : normalizePath(firstArrayValue(value));
    }

    private String requestMethod(Map<String, String> arguments) {
        String method = firstArrayValue(firstNonBlank(arguments.get("method"), arguments.get("methods")));
        if (method == null || method.isBlank()) {
            return "ANY";
        }
        String normalized = method.replace("RequestMethod.", "").replace("HttpMethod.", "").strip();
        int dot = normalized.lastIndexOf('.');
        return (dot >= 0 ? normalized.substring(dot + 1) : normalized).toUpperCase(Locale.ROOT);
    }

    private String firstArrayValue(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.strip();
        if ((normalized.startsWith("{") && normalized.endsWith("}"))
                || (normalized.startsWith("[") && normalized.endsWith("]"))) {
            normalized = normalized.substring(1, normalized.length() - 1).strip();
        }
        int comma = normalized.indexOf(',');
        if (comma >= 0) {
            normalized = normalized.substring(0, comma).strip();
        }
        return stripQuotes(normalized);
    }

    private String normalizePath(String path) {
        String value = stripQuotes(path == null ? "" : path.strip());
        if (value.isBlank() || "/".equals(value)) {
            return value.isBlank() ? "" : "/";
        }
        return value.startsWith("/") ? value : "/" + value;
    }

    private String joinPaths(String base, String path) {
        String left = normalizePath(base);
        String right = normalizePath(path);
        if (left.isBlank() || "/".equals(left)) {
            return right.isBlank() ? left : right;
        }
        if (right.isBlank() || "/".equals(right)) {
            return left;
        }
        return left.endsWith("/") ? left.substring(0, left.length() - 1) + right : left + right;
    }

    private String stripQuotes(String value) {
        if (value != null && value.length() >= 2
                && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value == null ? "" : value;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private record Endpoint(String httpMethod, String path, String annotationName) {
    }
}
