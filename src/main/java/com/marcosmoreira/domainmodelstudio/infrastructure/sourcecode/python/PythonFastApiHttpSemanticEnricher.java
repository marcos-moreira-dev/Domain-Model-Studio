package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMember;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRole;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detecta endpoints FastAPI sin ejecutar imports del proyecto. La evidencia combina procedencia de import,
 * llamadas constructoras capturadas por AST y decoradores HTTP sobre funciones/métodos.
 */
final class PythonFastApiHttpSemanticEnricher {
    private static final String FRAMEWORK = "fastapi";
    private static final Pattern STRING_LITERAL = Pattern.compile("[\\\"']([^\\\"']*)[\\\"']");
    private static final Pattern METHODS_LIST = Pattern.compile("methods\\s*=\\s*[\\[(]([^\\])}]*)[\\])]");
    private static final Map<String, String> HTTP_METHODS = Map.of(
            "get", "GET",
            "post", "POST",
            "put", "PUT",
            "delete", "DELETE",
            "patch", "PATCH",
            "options", "OPTIONS",
            "head", "HEAD");

    ParsedCodeProject enrich(ParsedCodeProject project) {
        if (project == null || project.types().isEmpty()) {
            return project;
        }
        List<ParsedCodeType> types = new ArrayList<>(project.types().size());
        for (ParsedCodeType type : project.types()) {
            ParsedCodeType enriched = enrichType(type);
            // El contenedor de funciones decoradas es evidencia transitoria del worker. Solo se
            // materializa en el modelo neutral/UML cuando un plugin demuestra semántica HTTP real.
            if (isModuleContainer(enriched)
                    && enriched.metadata().getOrDefault(ParsedCodeMetadataKeys.API_ENDPOINTS, "").isBlank()) {
                continue;
            }
            types.add(enriched);
        }
        return new ParsedCodeProject(project.projectName(), project.sourceRoots(), project.modules(),
                types, project.relations(), project.warnings());
    }

    private ParsedCodeType enrichType(ParsedCodeType type) {
        if (!isPython(type)) {
            return type;
        }
        Map<String, String> imported = importBindings(type.imports());
        Map<String, FastApiInstance> instances = fastApiInstances(type.members(), imported);
        if (instances.isEmpty()) {
            return type;
        }

        LinkedHashSet<String> endpoints = new LinkedHashSet<>();
        int evidenceCount = 0;
        for (ParsedCodeMember member : type.members()) {
            for (ParsedCodeAnnotation annotation : member.annotationDetails()) {
                List<String> discovered = endpointsFor(annotation, instances);
                if (!discovered.isEmpty()) {
                    endpoints.addAll(discovered);
                    evidenceCount++;
                }
            }
        }
        if (endpoints.isEmpty()) {
            return type;
        }

        Map<String, String> metadata = new LinkedHashMap<>(type.metadata());
        metadata.put(ParsedCodeMetadataKeys.API_ENDPOINTS, String.join(";", endpoints));
        metadata.put(ParsedCodeMetadataKeys.ROLE, ParsedCodeTypeRole.BACKEND_CONTROLLER.id());
        metadata.put(ParsedCodeMetadataKeys.FRAMEWORK_HINT, FRAMEWORK);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.FASTAPI_HTTP);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
        metadata.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "fastapi-http-endpoints");
        metadata.put("fastapi.httpEndpointCount", Integer.toString(endpoints.size()));
        metadata.put("fastapi.httpEvidenceCount", Integer.toString(evidenceCount));

        List<String> stereotypes = new ArrayList<>(type.stereotypes());
        addUnique(stereotypes, "backend-controller");
        addUnique(stereotypes, "fastapi");

        List<ParsedCodeFrameworkFacet> facets = new ArrayList<>(type.frameworkFacets());
        facets.add(new ParsedCodeFrameworkFacet(FRAMEWORK, "http-controller",
                Map.of("endpoints", String.join(";", endpoints), "evidenceCount", Integer.toString(evidenceCount)),
                type.sourceSpan(), ParsedCodeConfidence.HIGH));

        return new ParsedCodeType(type.id(), type.sourceRootId(), type.moduleId(), type.qualifiedName(),
                type.simpleName(), type.kind(), type.sourcePath(), type.packageName(), type.members(),
                type.annotations(), metadata, type.imports(), type.annotationDetails(), type.modifiers(),
                stereotypes, facets, type.sourceSpan(), type.confidence());
    }

    private static Map<String, FastApiInstance> fastApiInstances(List<ParsedCodeMember> members,
                                                                  Map<String, String> imports) {
        Map<String, FastApiInstance> out = new LinkedHashMap<>();
        for (ParsedCodeMember member : members) {
            String call = member.metadata().getOrDefault("python.assignmentCall", "");
            if (call.isBlank()) continue;
            String resolved = resolveSymbol(imports, call);
            if (!"fastapi.FastAPI".equals(resolved) && !"fastapi.APIRouter".equals(resolved)) {
                continue;
            }
            String prefix = stripStringLiteral(member.metadata().getOrDefault("python.assignmentCallKeyword.prefix", ""));
            out.put(member.name(), new FastApiInstance(resolved.endsWith("APIRouter") ? "router" : "application", prefix));
        }
        return Map.copyOf(out);
    }

    private static List<String> endpointsFor(ParsedCodeAnnotation annotation,
                                              Map<String, FastApiInstance> instances) {
        String name = annotation.name();
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return List.of();
        }
        String owner = name.substring(0, dot);
        String operation = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        FastApiInstance instance = instances.get(owner);
        if (instance == null) {
            return List.of();
        }
        String path = firstStringLiteral(annotation.rawText());
        if (path.isBlank()) {
            return List.of();
        }
        String fullPath = joinPaths(instance.prefix(), path);
        String method = HTTP_METHODS.get(operation);
        if (method != null) {
            return List.of(method + " " + fullPath);
        }
        if (!"api_route".equals(operation)) {
            return List.of();
        }
        List<String> methods = methodsFromRaw(annotation.rawText());
        if (methods.isEmpty()) {
            return List.of("ANY " + fullPath);
        }
        return methods.stream().map(item -> item + " " + fullPath).toList();
    }

    private static Map<String, String> importBindings(List<ParsedCodeImport> imports) {
        Map<String, String> out = new LinkedHashMap<>();
        for (ParsedCodeImport item : imports) {
            String local = item.alias().isBlank() ? localName(item.qualifiedName()) : item.alias();
            if (!local.isBlank()) {
                out.putIfAbsent(local, item.qualifiedName());
            }
        }
        return Map.copyOf(out);
    }

    private static String resolveSymbol(Map<String, String> imports, String expression) {
        String value = expression == null ? "" : expression.strip();
        if (value.isBlank()) return "";
        int dot = value.indexOf('.');
        String first = dot < 0 ? value : value.substring(0, dot);
        String resolved = imports.get(first);
        if (resolved == null || resolved.isBlank()) {
            return value;
        }
        return dot < 0 ? resolved : resolved + value.substring(dot);
    }

    private static List<String> methodsFromRaw(String raw) {
        Matcher matcher = METHODS_LIST.matcher(raw == null ? "" : raw);
        if (!matcher.find()) return List.of();
        LinkedHashSet<String> methods = new LinkedHashSet<>();
        Matcher strings = STRING_LITERAL.matcher(matcher.group(1));
        while (strings.find()) {
            String method = strings.group(1).strip().toUpperCase(Locale.ROOT);
            if (!method.isBlank()) methods.add(method);
        }
        return List.copyOf(methods);
    }

    private static String firstStringLiteral(String raw) {
        Matcher matcher = STRING_LITERAL.matcher(raw == null ? "" : raw);
        return matcher.find() ? matcher.group(1).strip() : "";
    }

    private static String stripStringLiteral(String raw) {
        String text = raw == null ? "" : raw.strip();
        if (text.length() >= 2) {
            char first = text.charAt(0);
            char last = text.charAt(text.length() - 1);
            if ((first == '\'' && last == '\'') || (first == '"' && last == '"')) {
                return text.substring(1, text.length() - 1).strip();
            }
        }
        return text;
    }

    private static String joinPaths(String left, String right) {
        String a = normalizePath(left);
        String b = normalizePath(right);
        if (a.isBlank() || "/".equals(a)) return b.isBlank() ? "/" : b;
        if (b.isBlank() || "/".equals(b)) return a;
        return normalizePath(a + "/" + b);
    }

    private static String normalizePath(String raw) {
        String path = raw == null ? "" : raw.strip().replace('\\', '/');
        if (path.isBlank()) return "";
        path = path.replaceAll("/+", "/");
        path = path.replaceAll("/+$", "");
        return path.startsWith("/") ? path : "/" + path;
    }

    private static String localName(String qualified) {
        String value = qualified == null ? "" : qualified.strip();
        int dot = value.lastIndexOf('.');
        return dot < 0 ? value : value.substring(dot + 1);
    }

    private static boolean isModuleContainer(ParsedCodeType type) {
        return Boolean.parseBoolean(type.metadata().getOrDefault("python.moduleContainer", "false"));
    }

    private static boolean isPython(ParsedCodeType type) {
        return "python".equalsIgnoreCase(type.metadata().getOrDefault(ParsedCodeMetadataKeys.LANGUAGE, ""))
                || type.id().startsWith("python:") || type.id().startsWith("python-module-functions:");
    }

    private static void addUnique(List<String> values, String value) {
        if (values.stream().noneMatch(existing -> existing.equalsIgnoreCase(value))) {
            values.add(value);
        }
    }

    private record FastApiInstance(String kind, String prefix) {}
}
