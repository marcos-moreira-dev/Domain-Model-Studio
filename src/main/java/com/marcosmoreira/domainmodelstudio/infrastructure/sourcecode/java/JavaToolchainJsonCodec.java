package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JSON mínimo, autocontenido y determinista para el puente entre DMS y un JDK externo. */
final class JavaToolchainJsonCodec {
    private JavaToolchainJsonCodec() {}

    static String toJson(Object value) {
        StringBuilder out = new StringBuilder(8192);
        write(value, out);
        return out.toString();
    }

    static <T> T fromJson(String json, Class<T> type) {
        Object parsed = new Parser(json).parse();
        return type.cast(convert(parsed, type));
    }

    static Object parse(String json) {
        return new Parser(json).parse();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Object value, Type targetType) {
        if (targetType instanceof WildcardType wildcardType) {
            Type[] upper = wildcardType.getUpperBounds();
            return convert(value, upper.length == 0 ? Object.class : upper[0]);
        }
        if (targetType instanceof ParameterizedType parameterizedType) {
            Type raw = parameterizedType.getRawType();
            if (raw == List.class || raw == java.util.Collection.class) {
                List<?> source = value instanceof List<?> list ? list : List.of();
                Type itemType = parameterizedType.getActualTypeArguments()[0];
                List<Object> result = new ArrayList<>(source.size());
                for (Object item : source) {
                    result.add(convert(item, itemType));
                }
                return List.copyOf(result);
            }
            if (raw == Map.class) {
                Map<?, ?> source = value instanceof Map<?, ?> map ? map : Map.of();
                Type keyType = parameterizedType.getActualTypeArguments()[0];
                Type valueType = parameterizedType.getActualTypeArguments()[1];
                LinkedHashMap<Object, Object> result = new LinkedHashMap<>();
                source.forEach((key, item) -> result.put(convert(key, keyType), convert(item, valueType)));
                return Map.copyOf(result);
            }
            return convert(value, raw);
        }
        if (!(targetType instanceof Class<?> targetClass)) {
            return value;
        }
        if (value == null) {
            if (targetClass.isPrimitive()) {
                if (targetClass == boolean.class) return false;
                if (targetClass == char.class) return '\0';
                return 0;
            }
            return null;
        }
        if (targetClass == Object.class || targetClass.isInstance(value)) {
            return value;
        }
        if (targetClass == String.class) {
            return String.valueOf(value);
        }
        if (targetClass == Path.class) {
            return Path.of(String.valueOf(value));
        }
        if (targetClass == int.class || targetClass == Integer.class) {
            return ((Number) value).intValue();
        }
        if (targetClass == long.class || targetClass == Long.class) {
            return ((Number) value).longValue();
        }
        if (targetClass == double.class || targetClass == Double.class) {
            return ((Number) value).doubleValue();
        }
        if (targetClass == boolean.class || targetClass == Boolean.class) {
            return value instanceof Boolean bool ? bool : Boolean.parseBoolean(String.valueOf(value));
        }
        if (targetClass.isEnum()) {
            return Enum.valueOf((Class<? extends Enum>) targetClass, String.valueOf(value));
        }
        if (targetClass.isRecord()) {
            if (!(value instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("Se esperaba un objeto JSON para " + targetClass.getName());
            }
            try {
                RecordComponent[] components = targetClass.getRecordComponents();
                Class<?>[] parameterTypes = new Class<?>[components.length];
                Object[] arguments = new Object[components.length];
                for (int i = 0; i < components.length; i++) {
                    RecordComponent component = components[i];
                    parameterTypes[i] = component.getType();
                    arguments[i] = convert(map.get(component.getName()), component.getGenericType());
                }
                Constructor<?> constructor = targetClass.getDeclaredConstructor(parameterTypes);
                constructor.setAccessible(true);
                return constructor.newInstance(arguments);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("No se pudo reconstruir " + targetClass.getName(), exception);
            }
        }
        throw new IllegalArgumentException("Tipo JSON no soportado: " + targetClass.getName());
    }

    private static void write(Object value, StringBuilder out) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof String text) {
            writeString(text, out);
        } else if (value instanceof Path path) {
            writeString(path.toString(), out);
        } else if (value instanceof Enum<?> enumeration) {
            writeString(enumeration.name(), out);
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else if (value instanceof Map<?, ?> map) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) out.append(',');
                first = false;
                writeString(String.valueOf(entry.getKey()), out);
                out.append(':');
                write(entry.getValue(), out);
            }
            out.append('}');
        } else if (value instanceof Iterable<?> iterable) {
            out.append('[');
            boolean first = true;
            for (Object item : iterable) {
                if (!first) out.append(',');
                first = false;
                write(item, out);
            }
            out.append(']');
        } else if (value.getClass().isArray()) {
            out.append('[');
            int length = java.lang.reflect.Array.getLength(value);
            for (int i = 0; i < length; i++) {
                if (i > 0) out.append(',');
                write(java.lang.reflect.Array.get(value, i), out);
            }
            out.append(']');
        } else if (value.getClass().isRecord()) {
            out.append('{');
            boolean first = true;
            try {
                for (RecordComponent component : value.getClass().getRecordComponents()) {
                    if (!first) out.append(',');
                    first = false;
                    writeString(component.getName(), out);
                    out.append(':');
                    write(component.getAccessor().invoke(value), out);
                }
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("No se pudo serializar record " + value.getClass().getName(), exception);
            }
            out.append('}');
        } else {
            writeString(String.valueOf(value), out);
        }
    }

    private static void writeString(String text, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        out.append(String.format("\\u%04x", (int) ch));
                    } else {
                        out.append(ch);
                    }
                }
            }
        }
        out.append('"');
    }

    private static final class Parser {
        private final String input;
        private int index;

        private Parser(String input) {
            this.input = input == null ? "" : input;
        }

        Object parse() {
            skipWhitespace();
            Object value = parseValue();
            skipWhitespace();
            if (index != input.length()) {
                throw error("Contenido adicional después del JSON");
            }
            return value;
        }

        private Object parseValue() {
            skipWhitespace();
            if (index >= input.length()) throw error("JSON incompleto");
            return switch (input.charAt(index)) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't' -> parseLiteral("true", Boolean.TRUE);
                case 'f' -> parseLiteral("false", Boolean.FALSE);
                case 'n' -> parseLiteral("null", null);
                default -> parseNumber();
            };
        }

        private Map<String, Object> parseObject() {
            index++;
            LinkedHashMap<String, Object> result = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) { index++; return result; }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                result.put(key, parseValue());
                skipWhitespace();
                if (peek('}')) { index++; return result; }
                expect(',');
            }
        }

        private List<Object> parseArray() {
            index++;
            List<Object> result = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) { index++; return result; }
            while (true) {
                result.add(parseValue());
                skipWhitespace();
                if (peek(']')) { index++; return result; }
                expect(',');
            }
        }

        private String parseString() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (index < input.length()) {
                char ch = input.charAt(index++);
                if (ch == '"') return out.toString();
                if (ch != '\\') { out.append(ch); continue; }
                if (index >= input.length()) throw error("Escape incompleto");
                char escaped = input.charAt(index++);
                switch (escaped) {
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    case '/' -> out.append('/');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        if (index + 4 > input.length()) throw error("Unicode incompleto");
                        out.append((char) Integer.parseInt(input.substring(index, index + 4), 16));
                        index += 4;
                    }
                    default -> throw error("Escape inválido");
                }
            }
            throw error("String sin cierre");
        }

        private Object parseLiteral(String literal, Object value) {
            if (!input.startsWith(literal, index)) throw error("Literal inválido");
            index += literal.length();
            return value;
        }

        private Number parseNumber() {
            int start = index;
            if (peek('-')) index++;
            while (index < input.length() && Character.isDigit(input.charAt(index))) index++;
            boolean decimal = false;
            if (peek('.')) {
                decimal = true;
                index++;
                while (index < input.length() && Character.isDigit(input.charAt(index))) index++;
            }
            if (index == start) throw error("Valor JSON desconocido");
            String raw = input.substring(start, index);
            return decimal ? Double.parseDouble(raw) : Long.parseLong(raw);
        }

        private void expect(char expected) {
            skipWhitespace();
            if (index >= input.length() || input.charAt(index) != expected) {
                throw error("Se esperaba '" + expected + "'");
            }
            index++;
        }

        private boolean peek(char expected) {
            return index < input.length() && input.charAt(index) == expected;
        }

        private void skipWhitespace() {
            while (index < input.length() && Character.isWhitespace(input.charAt(index))) index++;
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " en posición " + index);
        }
    }
}
