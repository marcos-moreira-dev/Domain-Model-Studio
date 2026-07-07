package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parser JSON mínimo y privado para el protocolo del proceso Node.js. */
final class CompilerApiJsonParser {
    private final String text;
    private int index;

    private CompilerApiJsonParser(String text) {
        this.text = text == null ? "" : text;
    }

    static Object parse(String text) {
        CompilerApiJsonParser parser = new CompilerApiJsonParser(text);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.end()) {
            throw parser.error("Contenido JSON inesperado");
        }
        return value;
    }

    private Object readValue() {
        skipWhitespace();
        if (end()) throw error("Se esperaba un valor JSON");
        return switch (peek()) {
            case '{' -> readObject();
            case '[' -> readArray();
            case '"' -> readString();
            case 't' -> readLiteral("true", Boolean.TRUE);
            case 'f' -> readLiteral("false", Boolean.FALSE);
            case 'n' -> readLiteral("null", null);
            default -> readNumber();
        };
    }

    private Map<String, Object> readObject() {
        expect('{');
        Map<String, Object> out = new LinkedHashMap<>();
        skipWhitespace();
        if (consume('}')) return out;
        while (true) {
            String key = readString();
            expect(':');
            out.put(key, readValue());
            skipWhitespace();
            if (consume('}')) return out;
            expect(',');
        }
    }

    private List<Object> readArray() {
        expect('[');
        List<Object> out = new ArrayList<>();
        skipWhitespace();
        if (consume(']')) return out;
        while (true) {
            out.add(readValue());
            skipWhitespace();
            if (consume(']')) return out;
            expect(',');
        }
    }

    private String readString() {
        skipWhitespace();
        expectRaw('"');
        StringBuilder out = new StringBuilder();
        while (!end()) {
            char current = text.charAt(index++);
            if (current == '"') return out.toString();
            if (current != '\\') {
                out.append(current);
                continue;
            }
            if (end()) throw error("Escape JSON incompleto");
            char escaped = text.charAt(index++);
            switch (escaped) {
                case '"' -> out.append('"');
                case '\\' -> out.append('\\');
                case '/' -> out.append('/');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'u' -> out.append(readUnicode());
                default -> throw error("Escape JSON no soportado: \\" + escaped);
            }
        }
        throw error("String JSON sin cierre");
    }

    private char readUnicode() {
        if (index + 4 > text.length()) throw error("Escape unicode incompleto");
        String hex = text.substring(index, index + 4);
        index += 4;
        try {
            return (char) Integer.parseInt(hex, 16);
        } catch (NumberFormatException exception) {
            throw error("Escape unicode inválido");
        }
    }

    private Object readNumber() {
        skipWhitespace();
        int start = index;
        if (!end() && peek() == '-') index++;
        while (!end() && Character.isDigit(peek())) index++;
        if (!end() && peek() == '.') {
            index++;
            while (!end() && Character.isDigit(peek())) index++;
        }
        if (!end() && (peek() == 'e' || peek() == 'E')) {
            index++;
            if (!end() && (peek() == '+' || peek() == '-')) index++;
            while (!end() && Character.isDigit(peek())) index++;
        }
        if (start == index) throw error("Número JSON inválido");
        try {
            return Double.parseDouble(text.substring(start, index));
        } catch (NumberFormatException exception) {
            throw error("Número JSON inválido");
        }
    }

    private Object readLiteral(String literal, Object value) {
        skipWhitespace();
        if (!text.startsWith(literal, index)) throw error("Literal JSON inválido");
        index += literal.length();
        return value;
    }

    private void expect(char expected) {
        skipWhitespace();
        expectRaw(expected);
    }

    private void expectRaw(char expected) {
        if (end() || text.charAt(index) != expected) throw error("Se esperaba '" + expected + "'");
        index++;
    }

    private boolean consume(char expected) {
        skipWhitespace();
        if (!end() && peek() == expected) {
            index++;
            return true;
        }
        return false;
    }

    private void skipWhitespace() {
        while (!end() && Character.isWhitespace(peek())) index++;
    }

    private char peek() { return text.charAt(index); }
    private boolean end() { return index >= text.length(); }
    private IllegalArgumentException error(String message) { return new IllegalArgumentException(message + " en posición " + index); }
}
