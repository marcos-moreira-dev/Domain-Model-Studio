package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.*;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Codec estricto del catálogo semántico; su esquema no se confunde con el catálogo de compatibilidad. */
public final class SemanticSupportCatalogJsonCodec {
    public static final int SCHEMA_VERSION = 1;

    public SemanticSupportCatalog decode(String rawJson) {
        Map<String, Object> root = object(MinimalJsonParser.parse(rawJson), "raíz");
        int schema = integer(root.get("schemaVersion"), "schemaVersion");
        if (schema != SCHEMA_VERSION) throw new IllegalArgumentException("Versión de esquema semántico no soportada: " + schema);
        Map<String, Object> metadata = object(root.get("metadata"), "metadata");
        SemanticSupportCatalogMetadata catalogMetadata = new SemanticSupportCatalogMetadata(
                string(metadata.get("id"), "metadata.id", false), schema,
                string(metadata.get("revision"), "metadata.revision", false),
                date(string(metadata.get("verifiedOn"), "metadata.verifiedOn", true)),
                string(metadata.get("description"), "metadata.description", true));
        List<SemanticSupportProfile> profiles = new ArrayList<>();
        for (Object rawProfile : array(root.get("profiles"), "profiles")) profiles.add(profile(object(rawProfile, "profile")));
        SemanticSupportCatalog catalog = new SemanticSupportCatalog(catalogMetadata, profiles);
        List<String> problems = new SemanticSupportCatalogValidator().validate(catalog);
        if (!problems.isEmpty()) throw new IllegalArgumentException("Catálogo semántico inválido: " + String.join(" | ", problems));
        return catalog;
    }

    private SemanticSupportProfile profile(Map<String, Object> value) {
        SourceLanguage language = SourceLanguage.fromId(string(value.get("language"), "profile.language", false));
        if (language == SourceLanguage.UNKNOWN) throw new IllegalArgumentException("Lenguaje semántico no soportado: " + value.get("language"));
        SourceCodeSemanticSupportLevel level = enumValue(SourceCodeSemanticSupportLevel.class, value.get("supportLevel"), "profile.supportLevel");
        Set<String> aliases = new LinkedHashSet<>();
        for (Object alias : array(value.get("aliases"), "profile.aliases")) aliases.add(string(alias, "profile.alias", false));
        List<SemanticSupportCapability> capabilities = new ArrayList<>();
        for (Object capability : array(value.get("capabilities"), "profile.capabilities")) capabilities.add(capability(object(capability, "capability")));
        Map<String, String> metadata = stringMap(object(value.get("metadata"), "profile.metadata"), "profile.metadata");
        return new SemanticSupportProfile(string(value.get("technologyId"), "profile.technologyId", false),
                string(value.get("displayName"), "profile.displayName", false), language, level, aliases,
                capabilities, string(value.get("cautionMessage"), "profile.cautionMessage", true), metadata);
    }

    private SemanticSupportCapability capability(Map<String, Object> value) {
        Set<SourceCodeSemanticEvidenceKind> evidence = new LinkedHashSet<>();
        for (Object raw : array(value.get("evidenceKinds"), "capability.evidenceKinds")) {
            evidence.add(enumValue(SourceCodeSemanticEvidenceKind.class, raw, "capability.evidenceKind"));
        }
        List<String> limitations = new ArrayList<>();
        for (Object raw : array(value.get("limitations"), "capability.limitations")) limitations.add(string(raw, "capability.limitation", false));
        return new SemanticSupportCapability(string(value.get("id"), "capability.id", false),
                string(value.get("displayName"), "capability.displayName", false),
                enumValue(SemanticCapabilitySupportLevel.class, value.get("supportLevel"), "capability.supportLevel"),
                string(value.get("supportedSemantics"), "capability.supportedSemantics", true), evidence, limitations);
    }

    private static LocalDate date(String raw) {
        if (raw.isBlank()) return null;
        try { return LocalDate.parse(raw); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException("Fecha semántica inválida: " + raw, e); }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value, String label) {
        if (!(value instanceof Map<?, ?> map)) throw new IllegalArgumentException("Se esperaba objeto JSON en " + label + ".");
        return (Map<String, Object>) map;
    }
    @SuppressWarnings("unchecked")
    private static List<Object> array(Object value, String label) {
        if (!(value instanceof List<?> list)) throw new IllegalArgumentException("Se esperaba arreglo JSON en " + label + ".");
        return (List<Object>) list;
    }
    private static String string(Object value, String label, boolean blank) {
        if (!(value instanceof String text)) throw new IllegalArgumentException("Se esperaba string JSON en " + label + ".");
        String normalized = text.strip();
        if (!blank && normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
    private static int integer(Object value, String label) {
        if (!(value instanceof Number number) || number.doubleValue() != number.intValue()) throw new IllegalArgumentException("Se esperaba entero JSON en " + label + ".");
        return number.intValue();
    }
    private static <E extends Enum<E>> E enumValue(Class<E> type, Object value, String label) {
        String raw = string(value, label, false);
        try { return Enum.valueOf(type, raw); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Valor no soportado en " + label + ": " + raw, e); }
    }
    private static Map<String, String> stringMap(Map<String, Object> values, String label) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        values.forEach((key, value) -> result.put(key, string(value, label + "." + key, true)));
        return Map.copyOf(result);
    }
}
