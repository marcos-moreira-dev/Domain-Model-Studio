package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogMetadata;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityRule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityTechnology;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityTechnologyKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityVersionRange;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Codec estable del snapshot persistido. No comparte formato con package.json ni ejecuta descriptores. */
public final class CompatibilityCatalogJsonCodec {
    public static final int SCHEMA_VERSION = 1;

    public String encode(CompatibilityCatalog catalog) {
        if (catalog == null) {
            throw new IllegalArgumentException("El catálogo no puede ser nulo.");
        }
        StringBuilder json = new StringBuilder(2048);
        json.append("{\n");
        field(json, 1, "schemaVersion", Integer.toString(SCHEMA_VERSION), true);
        json.append(indent(1)).append(quote("metadata")).append(": ");
        appendMetadata(json, catalog.metadata(), 1);
        json.append(",\n");
        json.append(indent(1)).append(quote("rules")).append(": [");
        if (!catalog.rules().isEmpty()) {
            json.append('\n');
            for (int i = 0; i < catalog.rules().size(); i++) {
                json.append(indent(2));
                appendRule(json, catalog.rules().get(i), 2);
                if (i + 1 < catalog.rules().size()) {
                    json.append(',');
                }
                json.append('\n');
            }
            json.append(indent(1));
        }
        json.append("]\n}");
        return json.toString();
    }

    public CompatibilityCatalog decode(String rawJson) {
        Map<String, Object> root = requiredObject(MinimalJsonParser.parse(rawJson), "raíz");
        int schemaVersion = requiredInt(root.get("schemaVersion"), "schemaVersion");
        if (schemaVersion != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Versión de esquema de catálogo no soportada: " + schemaVersion);
        }

        CompatibilityCatalogMetadata metadata = readMetadata(requiredObject(root.get("metadata"), "metadata"));
        List<CompatibilityRule> rules = new ArrayList<>();
        for (Object value : requiredArray(root.get("rules"), "rules")) {
            rules.add(readRule(requiredObject(value, "rule")));
        }
        return new CompatibilityCatalog(metadata, rules);
    }

    private static void appendMetadata(StringBuilder json, CompatibilityCatalogMetadata metadata, int level) {
        json.append("{\n");
        field(json, level + 1, "id", quote(metadata.id()), true);
        field(json, level + 1, "revision", quote(metadata.revision()), true);
        field(json, level + 1, "verifiedOn", quote(metadata.verifiedOn() == null ? "" : metadata.verifiedOn().toString()), true);
        field(json, level + 1, "description", quote(metadata.description()), false);
        json.append(indent(level)).append('}');
    }

    private static void appendRule(StringBuilder json, CompatibilityRule rule, int level) {
        json.append("{\n");
        field(json, level + 1, "id", quote(rule.id()), true);
        objectField(json, level + 1, "subjectTechnology", builder -> appendTechnology(builder, rule.subjectTechnology(), level + 1), true);
        objectField(json, level + 1, "subjectVersions", builder -> appendRange(builder, rule.subjectVersions(), level + 1), true);
        objectField(json, level + 1, "requiredTechnology", builder -> appendTechnology(builder, rule.requiredTechnology(), level + 1), true);
        objectField(json, level + 1, "supportedVersions", builder -> appendRange(builder, rule.supportedVersions(), level + 1), true);
        field(json, level + 1, "rationale", quote(rule.rationale()), true);
        field(json, level + 1, "reference", quote(rule.reference()), false);
        json.append(indent(level)).append('}');
    }

    private static void appendTechnology(StringBuilder json, CompatibilityTechnology technology, int level) {
        json.append("{\n");
        field(json, level + 1, "id", quote(technology.id()), true);
        field(json, level + 1, "displayName", quote(technology.displayName()), true);
        field(json, level + 1, "kind", quote(technology.kind().name()), true);
        field(json, level + 1, "language", quote(technology.language().id()), false);
        json.append(indent(level)).append('}');
    }

    private static void appendRange(StringBuilder json, CompatibilityVersionRange range, int level) {
        json.append("{\n");
        field(json, level + 1, "minimum", quote(range.minimum() == null ? "" : range.minimum().raw()), true);
        field(json, level + 1, "minimumInclusive", Boolean.toString(range.minimumInclusive()), true);
        field(json, level + 1, "maximum", quote(range.maximum() == null ? "" : range.maximum().raw()), true);
        field(json, level + 1, "maximumInclusive", Boolean.toString(range.maximumInclusive()), true);
        field(json, level + 1, "displayExpression", quote(range.displayExpression()), false);
        json.append(indent(level)).append('}');
    }

    private static CompatibilityCatalogMetadata readMetadata(Map<String, Object> value) {
        String verifiedOnRaw = requiredString(value.get("verifiedOn"), "metadata.verifiedOn", true);
        LocalDate verifiedOn = null;
        if (!verifiedOnRaw.isBlank()) {
            try {
                verifiedOn = LocalDate.parse(verifiedOnRaw);
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException("Fecha metadata.verifiedOn inválida: " + verifiedOnRaw, exception);
            }
        }
        return new CompatibilityCatalogMetadata(
                requiredString(value.get("id"), "metadata.id", false),
                requiredString(value.get("revision"), "metadata.revision", false),
                verifiedOn,
                requiredString(value.get("description"), "metadata.description", true)
        );
    }

    private static CompatibilityRule readRule(Map<String, Object> value) {
        return new CompatibilityRule(
                requiredString(value.get("id"), "rule.id", false),
                readTechnology(requiredObject(value.get("subjectTechnology"), "rule.subjectTechnology")),
                readRange(requiredObject(value.get("subjectVersions"), "rule.subjectVersions")),
                readTechnology(requiredObject(value.get("requiredTechnology"), "rule.requiredTechnology")),
                readRange(requiredObject(value.get("supportedVersions"), "rule.supportedVersions")),
                requiredString(value.get("rationale"), "rule.rationale", true),
                requiredString(value.get("reference"), "rule.reference", true)
        );
    }

    private static CompatibilityTechnology readTechnology(Map<String, Object> value) {
        String kindRaw = requiredString(value.get("kind"), "technology.kind", false);
        CompatibilityTechnologyKind kind;
        try {
            kind = CompatibilityTechnologyKind.valueOf(kindRaw);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Categoría de tecnología no soportada: " + kindRaw, exception);
        }
        String languageRaw = requiredString(value.get("language"), "technology.language", false);
        SourceLanguage language = SourceLanguage.fromId(languageRaw);
        if (language == SourceLanguage.UNKNOWN && !"unknown".equalsIgnoreCase(languageRaw)) {
            throw new IllegalArgumentException("Lenguaje de tecnología no soportado: " + languageRaw);
        }
        return new CompatibilityTechnology(
                requiredString(value.get("id"), "technology.id", false),
                requiredString(value.get("displayName"), "technology.displayName", false),
                kind,
                language
        );
    }

    private static CompatibilityVersionRange readRange(Map<String, Object> value) {
        CompatibilityVersion minimum = optionalVersion(requiredString(value.get("minimum"), "range.minimum", true));
        CompatibilityVersion maximum = optionalVersion(requiredString(value.get("maximum"), "range.maximum", true));
        return new CompatibilityVersionRange(
                minimum,
                requiredBoolean(value.get("minimumInclusive"), "range.minimumInclusive"),
                maximum,
                requiredBoolean(value.get("maximumInclusive"), "range.maximumInclusive"),
                requiredString(value.get("displayExpression"), "range.displayExpression", true)
        );
    }

    private static CompatibilityVersion optionalVersion(String raw) {
        if (raw.isBlank()) {
            return null;
        }
        return CompatibilityVersion.parse(raw)
                .orElseThrow(() -> new IllegalArgumentException("Versión de rango no comparable: " + raw));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> requiredObject(Object value, String label) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Se esperaba objeto JSON en " + label + ".");
        }
        return (Map<String, Object>) map;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> requiredArray(Object value, String label) {
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException("Se esperaba arreglo JSON en " + label + ".");
        }
        return (List<Object>) list;
    }

    private static String requiredString(Object value, String label, boolean allowBlank) {
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException("Se esperaba string JSON en " + label + ".");
        }
        String normalized = text.strip();
        if (!allowBlank && normalized.isBlank()) {
            throw new IllegalArgumentException("El campo " + label + " no puede estar vacío.");
        }
        return normalized;
    }

    private static boolean requiredBoolean(Object value, String label) {
        if (!(value instanceof Boolean bool)) {
            throw new IllegalArgumentException("Se esperaba boolean JSON en " + label + ".");
        }
        return bool;
    }

    private static int requiredInt(Object value, String label) {
        if (!(value instanceof Number number)) {
            throw new IllegalArgumentException("Se esperaba número JSON en " + label + ".");
        }
        double raw = number.doubleValue();
        int integer = number.intValue();
        if (raw != integer) {
            throw new IllegalArgumentException("Se esperaba entero JSON en " + label + ".");
        }
        return integer;
    }

    private static void field(StringBuilder json, int level, String name, String value, boolean comma) {
        json.append(indent(level)).append(quote(name)).append(": ").append(value);
        if (comma) {
            json.append(',');
        }
        json.append('\n');
    }

    private static void objectField(
            StringBuilder json,
            int level,
            String name,
            java.util.function.Consumer<StringBuilder> writer,
            boolean comma
    ) {
        json.append(indent(level)).append(quote(name)).append(": ");
        writer.accept(json);
        if (comma) {
            json.append(',');
        }
        json.append('\n');
    }

    private static String indent(int level) {
        return "  ".repeat(Math.max(0, level));
    }

    private static String quote(String value) {
        String text = value == null ? "" : value;
        StringBuilder escaped = new StringBuilder(text.length() + 8).append('"');
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) ch));
                    } else {
                        escaped.append(ch);
                    }
                }
            }
        }
        return escaped.append('"').toString();
    }
}
