package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DefaultSourceCompatibilityCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CompatibilityCatalogJsonCodecTest {
    private final CompatibilityCatalogJsonCodec codec = new CompatibilityCatalogJsonCodec();

    @Test
    void shouldRoundTripMetadataTechnologiesAndRanges() {
        CompatibilityCatalog original = DefaultSourceCompatibilityCatalog.create();

        CompatibilityCatalog decoded = codec.decode(codec.encode(original));

        assertEquals(original.metadata(), decoded.metadata());
        assertEquals(original.rules().size(), decoded.rules().size());
        assertEquals(original.rules().getFirst(), decoded.rules().getFirst());
    }

    @Test
    void shouldRejectUnknownSchemaVersion() {
        String json = codec.encode(DefaultSourceCompatibilityCatalog.create())
                .replace("\"schemaVersion\": 1", "\"schemaVersion\": 99");

        assertThrows(IllegalArgumentException.class, () -> codec.decode(json));
    }
}
