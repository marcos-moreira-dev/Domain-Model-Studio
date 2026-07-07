package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extrae rutas HTTP desde clientes Angular/TypeScript conservando prefijos y placeholders auditables. */
final class TypeScriptApiClientRouteExtractor {
    private static final Pattern HTTP_MEMBER_CALL = Pattern.compile(
            "(?i)([A-Za-z_$][A-Za-z0-9_$.]*)\\s*\\.\\s*(get|post|put|delete|patch|head|options)\\s*(?:<[^;{}()]*>)?\\s*\\(");
    private static final Pattern AXIOS_CALL = Pattern.compile(
            "(?i)\\baxios\\s*\\.\\s*(get|post|put|delete|patch|head|options)\\s*\\(");
    private static final Pattern FETCH_CALL = Pattern.compile("(?i)\\bfetch\\s*\\(");
    private static final Pattern CONST_STRING = Pattern.compile(
            "(?m)(?:^|[;{}])\\s*(?:(?:public|private|protected|static|readonly)\\s+)*(?:const\\s+)?(?:this\\.)?([A-Za-z_$][A-Za-z0-9_$]*)\\s*(?::[^=;\\n]+)?=\\s*(['\"])(.*?)\\2");

    private TypeScriptApiClientRouteExtractor() {
    }

    static String apiClientRoutesFor(String source, List<TypeScriptToken> tokens, String simpleName,
                                     int bodyStart, int bodyEnd) {
        if (source == null || source.isBlank() || bodyStart < 0 || bodyEnd <= bodyStart) {
            return "";
        }
        int from = tokenOffset(tokens, bodyStart);
        int to = Math.min(source.length(), tokenOffset(tokens, bodyEnd));
        if (from < 0 || to <= from) {
            return "";
        }
        String classBody = source.substring(from, to);
        Map<String, String> constants = stringConstants(source, classBody);
        LinkedHashSet<String> routes = new LinkedHashSet<>();
        collectMemberCalls(classBody, constants, simpleName, routes);
        collectAxiosCalls(classBody, constants, routes);
        collectFetchCalls(classBody, constants, routes);
        return String.join(";", routes);
    }

    private static void collectMemberCalls(String body, Map<String, String> constants, String simpleName,
                                           Set<String> routes) {
        Matcher matcher = HTTP_MEMBER_CALL.matcher(body);
        while (matcher.find()) {
            String receiver = matcher.group(1);
            String method = matcher.group(2).toUpperCase(Locale.ROOT);
            if (!looksLikeHttpReceiver(receiver) && !looksLikeApiClient(simpleName)) {
                continue;
            }
            String expression = firstArgument(body, matcher.end() - 1);
            addResolved(routes, method, expression, constants);
        }
    }

    private static void collectAxiosCalls(String body, Map<String, String> constants, Set<String> routes) {
        Matcher matcher = AXIOS_CALL.matcher(body);
        while (matcher.find()) {
            addResolved(routes, matcher.group(1).toUpperCase(Locale.ROOT), firstArgument(body, matcher.end() - 1), constants);
        }
    }

    private static void collectFetchCalls(String body, Map<String, String> constants, Set<String> routes) {
        Matcher matcher = FETCH_CALL.matcher(body);
        while (matcher.find()) {
            String expression = firstArgument(body, matcher.end() - 1);
            String method = fetchMethodNear(body, matcher.end());
            addResolved(routes, method, expression, constants);
        }
    }

    private static String fetchMethodNear(String body, int afterOpen) {
        int end = Math.min(body.length(), afterOpen + 500);
        String window = body.substring(afterOpen, end);
        Matcher matcher = Pattern.compile("(?i)\\bmethod\\s*:\\s*['\"](GET|POST|PUT|DELETE|PATCH|HEAD|OPTIONS)['\"]").matcher(window);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : "GET";
    }

    private static void addResolved(Set<String> routes, String method, String expression, Map<String, String> constants) {
        String route = resolveExpression(expression, constants);
        if (!route.isBlank() && looksRouteLike(route)) {
            routes.add(method + " " + route);
        }
    }

    private static String resolveExpression(String expression, Map<String, String> constants) {
        String value = expression == null ? "" : expression.strip();
        if (value.isBlank()) {
            return "";
        }
        List<String> parts = splitTopLevelPlus(value);
        if (parts.size() > 1) {
            StringBuilder out = new StringBuilder();
            for (String part : parts) {
                String resolved = resolveAtomic(part, constants);
                if (resolved.isBlank()) {
                    resolved = placeholder(part);
                }
                out.append(resolved);
            }
            return normalizeRoute(out.toString());
        }
        return normalizeRoute(resolveAtomic(value, constants));
    }

    private static String resolveAtomic(String expression, Map<String, String> constants) {
        String value = stripOuterParentheses(expression == null ? "" : expression.strip());
        if (value.length() >= 2 && (value.charAt(0) == '\'' || value.charAt(0) == '"')
                && value.charAt(value.length() - 1) == value.charAt(0)) {
            return unescape(value.substring(1, value.length() - 1));
        }
        if (value.length() >= 2 && value.charAt(0) == '`' && value.charAt(value.length() - 1) == '`') {
            return resolveTemplate(value.substring(1, value.length() - 1), constants);
        }
        String key = normalizeReference(value);
        if (constants.containsKey(key)) {
            return constants.get(key);
        }
        if (constants.containsKey(simpleReference(key))) {
            return constants.get(simpleReference(key));
        }
        return placeholder(value);
    }

    private static String resolveTemplate(String template, Map<String, String> constants) {
        StringBuilder out = new StringBuilder();
        int cursor = 0;
        while (cursor < template.length()) {
            int open = template.indexOf("${", cursor);
            if (open < 0) {
                out.append(template.substring(cursor));
                break;
            }
            out.append(template, cursor, open);
            int close = findTemplateExpressionEnd(template, open + 2);
            if (close < 0) {
                out.append(template.substring(open));
                break;
            }
            String expression = template.substring(open + 2, close).strip();
            String key = normalizeReference(expression);
            String resolved = constants.getOrDefault(key, constants.getOrDefault(simpleReference(key), ""));
            out.append(resolved.isBlank() ? placeholder(expression) : resolved);
            cursor = close + 1;
        }
        return out.toString();
    }

    private static Map<String, String> stringConstants(String source, String classBody) {
        Map<String, String> out = new LinkedHashMap<>();
        collectConstants(source, out);
        collectConstants(classBody, out);
        return Map.copyOf(out);
    }

    private static void collectConstants(String text, Map<String, String> out) {
        Matcher matcher = CONST_STRING.matcher(text == null ? "" : text);
        while (matcher.find()) {
            String name = matcher.group(1).strip();
            String value = unescape(matcher.group(3));
            if (!name.isBlank() && !value.isBlank()) {
                out.put(name, value);
                out.put("this." + name, value);
            }
        }
    }

    private static String firstArgument(String body, int openParenIndex) {
        int start = Math.max(0, openParenIndex + 1);
        int round = 0;
        int square = 0;
        int curly = 0;
        char quote = '\0';
        boolean escaped = false;
        for (int i = start; i < body.length(); i++) {
            char current = body.charAt(i);
            if (quote != '\0') {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == quote) {
                    quote = '\0';
                }
                continue;
            }
            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
            } else if (current == '(') {
                round++;
            } else if (current == ')') {
                if (round == 0 && square == 0 && curly == 0) {
                    return body.substring(start, i).strip();
                }
                round = Math.max(0, round - 1);
            } else if (current == '[') {
                square++;
            } else if (current == ']') {
                square = Math.max(0, square - 1);
            } else if (current == '{') {
                curly++;
            } else if (current == '}') {
                curly = Math.max(0, curly - 1);
            } else if (current == ',' && round == 0 && square == 0 && curly == 0) {
                return body.substring(start, i).strip();
            }
        }
        return body.substring(start).strip();
    }

    private static List<String> splitTopLevelPlus(String expression) {
        List<String> out = new ArrayList<>();
        int start = 0;
        int round = 0;
        int square = 0;
        int curly = 0;
        char quote = '\0';
        boolean escaped = false;
        for (int i = 0; i < expression.length(); i++) {
            char current = expression.charAt(i);
            if (quote != '\0') {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == quote) {
                    quote = '\0';
                }
                continue;
            }
            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
            } else if (current == '(') {
                round++;
            } else if (current == ')') {
                round = Math.max(0, round - 1);
            } else if (current == '[') {
                square++;
            } else if (current == ']') {
                square = Math.max(0, square - 1);
            } else if (current == '{') {
                curly++;
            } else if (current == '}') {
                curly = Math.max(0, curly - 1);
            } else if (current == '+' && round == 0 && square == 0 && curly == 0) {
                out.add(expression.substring(start, i));
                start = i + 1;
            }
        }
        out.add(expression.substring(start));
        return out;
    }

    private static int findTemplateExpressionEnd(String template, int start) {
        int depth = 0;
        for (int i = start; i < template.length(); i++) {
            char current = template.charAt(i);
            if (current == '{') {
                depth++;
            } else if (current == '}') {
                if (depth == 0) {
                    return i;
                }
                depth--;
            }
        }
        return -1;
    }

    private static boolean looksLikeHttpReceiver(String receiver) {
        String normalized = receiver == null ? "" : receiver.toLowerCase(Locale.ROOT);
        return normalized.endsWith("http") || normalized.endsWith("httpclient") || normalized.endsWith("api")
                || normalized.endsWith("client") || normalized.contains(".http") || normalized.contains(".api");
    }

    private static boolean looksLikeApiClient(String simpleName) {
        String normalized = simpleName == null ? "" : simpleName.toLowerCase(Locale.ROOT);
        return normalized.contains("service") || normalized.contains("api") || normalized.contains("client")
                || normalized.contains("repository") || normalized.contains("gateway");
    }

    private static boolean looksRouteLike(String route) {
        String normalized = route == null ? "" : route.strip();
        return normalized.startsWith("/") || normalized.startsWith("http://") || normalized.startsWith("https://")
                || normalized.startsWith("{") || normalized.contains("/api/") || normalized.contains("/v1/")
                || normalized.contains("/v2/");
    }

    private static String normalizeRoute(String value) {
        String normalized = value == null ? "" : value.strip();
        return normalized.replaceAll("\\{\\s*([^{}]+?)\\s*}", "{$1}");
    }

    private static String placeholder(String expression) {
        String normalized = expression == null ? "" : expression.strip();
        if (normalized.isBlank()) {
            return "";
        }
        return "{" + normalizeReference(normalized) + "}";
    }

    private static String normalizeReference(String value) {
        return stripOuterParentheses(value == null ? "" : value.strip()).replaceAll("\\s+", "");
    }

    private static String simpleReference(String value) {
        String normalized = normalizeReference(value);
        return normalized.startsWith("this.") ? normalized.substring(5) : normalized;
    }

    private static String stripOuterParentheses(String value) {
        String normalized = value == null ? "" : value.strip();
        while (normalized.startsWith("(") && normalized.endsWith(")") && normalized.length() > 1) {
            normalized = normalized.substring(1, normalized.length() - 1).strip();
        }
        return normalized;
    }

    private static String unescape(String value) {
        return value == null ? "" : value.replace("\\'", "'").replace("\\\"", "\"").replace("\\`", "`");
    }

    private static int tokenOffset(List<TypeScriptToken> tokens, int tokenIndex) {
        if (tokens == null || tokenIndex < 0 || tokenIndex >= tokens.size()) {
            return -1;
        }
        return tokens.get(tokenIndex).index();
    }
}
