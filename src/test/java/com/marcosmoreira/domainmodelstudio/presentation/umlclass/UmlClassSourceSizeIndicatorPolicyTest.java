package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.List;
import org.junit.jupiter.api.Test;

class UmlClassSourceSizeIndicatorPolicyTest {

    private final UmlClassSourceSizeIndicatorPolicy policy = new UmlClassSourceSizeIndicatorPolicy();
    private final UmlClassSourceSizeIndicatorSettings.Thresholds thresholds =
            new UmlClassSourceSizeIndicatorSettings.Thresholds(500, 800);

    @Test
    void shouldClassifyPhysicalLineCountAtConfiguredBoundaries() {
        assertEquals(UmlClassSourceSizeIndicator.Level.NONE, policy.evaluate(node(499), thresholds).level());
        assertEquals(UmlClassSourceSizeIndicator.Level.WARNING, policy.evaluate(node(500), thresholds).level());
        assertEquals(UmlClassSourceSizeIndicator.Level.WARNING, policy.evaluate(node(799), thresholds).level());
        assertEquals(UmlClassSourceSizeIndicator.Level.CRITICAL, policy.evaluate(node(800), thresholds).level());
    }

    @Test
    void shouldExplainReasonAndThresholdsInTooltip() {
        UmlClassSourceSizeIndicator indicator = policy.evaluate(node(825), thresholds);

        assertTrue(indicator.tooltip().contains("825 líneas físicas"));
        assertTrue(indicator.tooltip().contains("aviso 500"));
        assertTrue(indicator.tooltip().contains("crítico 800"));
    }

    private UmlClassNode node(int physicalLines) {
        return new UmlClassNode(
                "demo.Type",
                "module",
                "Type",
                "demo",
                UmlClassKind.CLASS,
                UmlVisibility.PUBLIC,
                "",
                "",
                List.of(),
                "Source root: root | Source physical lines: " + physicalLines);
    }
}
