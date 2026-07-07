package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parser JSON mínimo y estricto compartido por infraestructura de análisis de código. */
public final class MinimalJsonParser {
    private final String source;
    private int index;

    private MinimalJsonParser(String source) {
        this.source = source == null ? "" : source;
    }

    public static Object parse(String source) {
        MinimalJsonParser parser = new MinimalJsonParser(source);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.end()) {
            throw parser.error("Contenido adicional después del valor JSON");
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> object(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    public static String string(Object value) {
        return value instanceof String text ? text : "";
    }

    @SuppressWarnings("unchecked")
    public static List<Object> array(Object value) {
        return value instanceof List<?> list ? (List<Object>) list : List.of();
    }

    private Object readValue() {
        skipWhitespace();
        if (end()) {
            throw error("Se esperaba un valor JSON");
        }
        char current = source.charAt(index);
        return switch (current) {
            case '{' -> readObject();
            case '[' -> readArray();
            case '"' -> readString();
            case 't' -> readLiteral("true", Boolean.TRUE);
            case 'f' -> readLiteral("false", Boolean.FALSE);
            case 'n' -> readLiteral("null", null);
            default -> {
                if (current == '-' || Character.isDigit(current)) {
                    yield readNumber();
                }
                throw error("Valor JSON inesperado");
            }
        };
    }

    private Map<String, Object> readObject() {
        expect('{');
        Map<String, Object> result = new LinkedHashMap<>();
        skipWhitespace();
        if (peek('}')) {
            index++;
            return result;
        }
        while (true) {
            skipWhitespace();
            String key = readString();
            skipWhitespace();
            expect(':');
            Object value = readValue();
            result.put(key, value);
            skipWhitespace();
            if (peek('}')) {
                index++;
                return result;
            }
            expect(',');
        }
    }

    private List<Object> readArray() {
        expect('[');
        List<Object> result = new ArrayList<>();
        skipWhitespace();
        if (peek(']')) {
            index++;
            return result;
        }
        while (true) {
            result.add(readValue());
            skipWhitespace();
            if (peek(']')) {
                index++;
                return result;
            }
            expect(',');
        }
    }

    private String readString() {
        expect('"');
        StringBuilder result = new StringBuilder();
        while (!end()) {
            char current = source.charAt(index++);
            if (current == '"') {
                return result.toString();
            }
            if (current != '\\') {
                result.append(current);
                continue;
            }
            if (end()) {
                throw error("Escape JSON incompleto");
            }
            char escaped = source.charAt(index++);
            switch (escaped) {
                case '"', '\\', '/' -> result.append(escaped);
                case 'b' -> result.append('\b');
                case 'f' -> result.append('\f');
                case 'n' -> result.append('\n');
                case 'r' -> result.append('\r');
                case 't' -> result.append('\t');
                case 'u' -> result.append(readUnicodeEscape());
                default -> throw error("Escape JSON inválido: \\" + escaped);
            }
        }
        throw error("Cadena JSON sin cierre");
    }

    private char readUnicodeEscape() {
        if (index + 4 > source.length()) {
            throw error("Escape unicode incompleto");
        }
        String hexadecimal = source.substring(index, index + 4);
        index += 4;
        try {
            return (char) Integer.parseInt(hexadecimal, 16);
        } catch (NumberFormatException exception) {
            throw error("Escape unicode inválido");
        }
    }

    private Object readLiteral(String expected, Object value) {
        if (!source.startsWith(expected, index)) {
            throw error("Literal JSON inválido");
        }
        index += expected.length();
        return value;
    }

    private Number readNumber() {
        int start = index;
        if (peek('-')) {
            index++;
        }
        readDigits();
        if (peek('.')) {
            index++;
            readDigits();
        }
        if (peek('e') || peek('E')) {
            index++;
            if (peek('+') || peek('-')) {
                index++;
            }
            readDigits();
        }
        String raw = source.substring(start, index);
        try {
            return raw.contains(".") || raw.contains("e") || raw.contains("E")
                    ? Double.parseDouble(raw)
                    : Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            throw error("Número JSON inválido");
        }
    }

    private void readDigits() {
        int start = index;
        while (!end() && Character.isDigit(source.charAt(index))) {
            index++;
        }
        if (start == index) {
            throw error("Se esperaban dígitos");
        }
    }

    private void skipWhitespace() {
        while (!end() && Character.isWhitespace(source.charAt(index))) {
            index++;
        }
    }

    private void expect(char expected) {
        skipWhitespace();
        if (end() || source.charAt(index) != expected) {
            throw error("Se esperaba '" + expected + "'");
        }
        index++;
    }

    private boolean peek(char expected) {
        return !end() && source.charAt(index) == expected;
    }

    private boolean end() {
        return index >= source.length();
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " en posición " + index + ".");
    }
}
