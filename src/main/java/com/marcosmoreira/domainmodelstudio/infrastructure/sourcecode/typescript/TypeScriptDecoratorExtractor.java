package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Extrae decoradores desde offsets reales de fuente sin convertir el parser léxico en un parser de framework. */
final class TypeScriptDecoratorExtractor {
    private TypeScriptDecoratorExtractor() {
    }

    static TypeScriptDecoratorDescriptor read(String source, List<TypeScriptToken> tokens, int atIndex) {
        if (tokens == null || atIndex < 0 || atIndex >= tokens.size() || !tokens.get(atIndex).is("@")) {
            return new TypeScriptDecoratorDescriptor("", "", Map.of(), Math.max(0, atIndex + 1));
        }
        int cursor = atIndex + 1;
        StringBuilder name = new StringBuilder();
        while (cursor < tokens.size()) {
            TypeScriptToken token = tokens.get(cursor);
            if (token.isIdentifier()) {
                if (!name.isEmpty() && name.charAt(name.length() - 1) != '.') {
                    break;
                }
                name.append(token.text());
                cursor++;
            } else if (token.is(".") && !name.isEmpty()) {
                name.append('.');
                cursor++;
            } else {
                break;
            }
        }
        String decoratorName = trimTrailingDot(name.toString());
        int startOffset = tokens.get(atIndex).index();
        int endOffset = cursor < tokens.size() ? tokens.get(cursor).index() : safeLength(source);
        String normalizedSource = source == null ? "" : source;
        int charCursor = Math.max(0, Math.min(endOffset, normalizedSource.length()));
        while (charCursor < normalizedSource.length() && Character.isWhitespace(normalizedSource.charAt(charCursor))) {
            charCursor++;
        }
        if (charCursor < normalizedSource.length() && normalizedSource.charAt(charCursor) == '(') {
            int close = findMatchingParenthesis(normalizedSource, charCursor);
            endOffset = close >= 0 ? close + 1 : normalizedSource.length();
        } else {
            endOffset = charCursor;
        }
        endOffset = Math.max(startOffset, Math.min(endOffset, normalizedSource.length()));
        String rawText = normalizedSource.isBlank() ? "@" + decoratorName : normalizedSource.substring(startOffset, endOffset).strip();
        Map<String, String> arguments = parseArguments(rawText);
        int nextToken = firstTokenAtOrAfter(tokens, cursor, endOffset);
        return new TypeScriptDecoratorDescriptor(decoratorName, rawText, arguments, nextToken);
    }

    private static Map<String, String> parseArguments(String rawText) {
        String raw = rawText == null ? "" : rawText.strip();
        int open = raw.indexOf('(');
        int close = raw.lastIndexOf(')');
        if (open < 0 || close <= open) {
            return Map.of();
        }
        String body = raw.substring(open + 1, close).strip();
        if (body.isBlank()) {
            return Map.of();
        }
        if (body.startsWith("{") && body.endsWith("}")) {
            return parseObjectLiteral(body.substring(1, body.length() - 1));
        }
        return Map.of("value", compact(body));
    }

    private static Map<String, String> parseObjectLiteral(String body) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String entry : splitTopLevel(body, ',')) {
            int colon = topLevelColon(entry);
            if (colon < 0) {
                String key = entry.strip();
                if (!key.isBlank()) {
                    out.put(key, "true");
                }
                continue;
            }
            String key = unquote(entry.substring(0, colon).strip());
            String value = compact(entry.substring(colon + 1));
            if (!key.isBlank() && !value.isBlank()) {
                out.put(key, value);
            }
        }
        return Map.copyOf(out);
    }

    private static List<String> splitTopLevel(String text, char separator) {
        List<String> out = new ArrayList<>();
        int start = 0;
        int round = 0;
        int square = 0;
        int curly = 0;
        char quote = '\0';
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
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
            } else if (current == separator && round == 0 && square == 0 && curly == 0) {
                out.add(text.substring(start, i));
                start = i + 1;
            }
        }
        out.add(text.substring(start));
        return out;
    }

    private static int topLevelColon(String text) {
        int round = 0;
        int square = 0;
        int curly = 0;
        char quote = '\0';
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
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
            } else if (current == ':' && round == 0 && square == 0 && curly == 0) {
                return i;
            }
        }
        return -1;
    }

    private static int findMatchingParenthesis(String source, int open) {
        int depth = 0;
        char quote = '\0';
        boolean escaped = false;
        for (int i = open; i < source.length(); i++) {
            char current = source.charAt(i);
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
                depth++;
            } else if (current == ')' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    private static int firstTokenAtOrAfter(List<TypeScriptToken> tokens, int start, int offset) {
        int cursor = Math.max(0, start);
        while (cursor < tokens.size() && tokens.get(cursor).index() < offset) {
            cursor++;
        }
        return cursor;
    }

    private static String compact(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ");
    }

    private static String unquote(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.length() >= 2) {
            char first = normalized.charAt(0);
            char last = normalized.charAt(normalized.length() - 1);
            if ((first == '\'' || first == '"' || first == '`') && first == last) {
                return normalized.substring(1, normalized.length() - 1);
            }
        }
        return normalized;
    }

    private static String trimTrailingDot(String value) {
        String normalized = value == null ? "" : value;
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static int safeLength(String source) {
        return source == null ? 0 : source.length();
    }
}
