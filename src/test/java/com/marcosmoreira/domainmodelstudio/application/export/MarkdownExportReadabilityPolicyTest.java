package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MarkdownExportReadabilityPolicyTest {

    private final MarkdownExportReadabilityPolicy policy = new MarkdownExportReadabilityPolicy();

    @Test
    void normalizeShouldKeepFrontmatterSeparatedAndCollapseExcessiveWhitespace() {
        String raw = "---\r\ndms_version: \"1\"  \r\ndiagram_type: \"uml-sequence\"\r\nimportable: true\r\n---\r\n# UML Secuencia\r\n\r\n\r\n\r\n# Mensajes   \r\n";

        String normalized = policy.normalize(raw);

        assertTrue(normalized.startsWith("---\ndms_version: \"1\"\ndiagram_type: \"uml-sequence\""));
        assertTrue(normalized.contains("---\n\n# UML Secuencia"));
        assertFalse(normalized.contains("\n\n\n\n"));
        assertFalse(normalized.contains("   \n"));
        assertTrue(normalized.endsWith("\n"));
    }

    @Test
    void importableProbeShouldDetectOfficialDmsMarkdown() {
        String official = "---\ndms_version: \"1\"\ndiagram_type: \"c4-context\"\nimportable: true\n---\n\n# Contexto\n";
        String plain = "# Solo texto\n";

        assertTrue(policy.looksLikeImportableDmsMarkdown(official));
        assertFalse(policy.looksLikeImportableDmsMarkdown(plain));
    }
}
