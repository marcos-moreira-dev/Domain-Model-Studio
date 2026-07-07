package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import java.util.List;
import java.util.Map;

/** Compatibilidad local; delega al parser JSON mínimo compartido del subsistema de código fuente. */
final class MinimalJsonParser {
    private MinimalJsonParser() {}
    static Object parse(String source) { return com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser.parse(source); }
    static Map<String, Object> object(Object value) { return com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser.object(value); }
    static String string(Object value) { return com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser.string(value); }
    static List<Object> array(Object value) { return com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser.array(value); }
}
