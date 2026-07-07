package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SvgExportReadabilityPolicyTest {

    private final SvgExportReadabilityPolicy policy = new SvgExportReadabilityPolicy();

    @Test
    void normalizeAndValidateShouldRequireDocumentarySvgContract() {
        String svg = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\r\n"
                + "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"900\" height=\"650\" viewBox=\"0 0 900 650\">\r\n"
                + "  <metadata>generated-by=Domain Model Studio</metadata>\r\n"
                + "</svg>   ";

        String normalized = policy.normalizeAndValidate(svg);

        assertTrue(normalized.startsWith("<?xml"));
        assertTrue(normalized.contains("viewBox=\"0 0 900 650\""));
        assertTrue(normalized.endsWith("\n"));
    }

    @Test
    void invalidSvgShouldFailBeforeWritingAProfessionalExport() {
        assertThrows(IllegalArgumentException.class, () -> policy.normalizeAndValidate("<svg></svg>"));
        assertFalse(policy.looksDocumentary("<svg></svg>"));
    }
}
