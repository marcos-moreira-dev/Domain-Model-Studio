package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticSupportCatalog;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Carga la semilla semántica versionada incluida con DMS. */
public final class EmbeddedSemanticSupportCatalogLoader {
    public static final String RESOURCE = "/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json";
    private final SemanticSupportCatalogJsonCodec codec;

    public EmbeddedSemanticSupportCatalogLoader() { this(new SemanticSupportCatalogJsonCodec()); }
    public EmbeddedSemanticSupportCatalogLoader(SemanticSupportCatalogJsonCodec codec) { this.codec = java.util.Objects.requireNonNull(codec, "codec"); }

    public SemanticSupportCatalog load() {
        try (InputStream stream = getClass().getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IllegalStateException("No se encontró el catálogo semántico embebido: " + RESOURCE);
            return codec.decode(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el catálogo semántico embebido.", e);
        }
    }
}
