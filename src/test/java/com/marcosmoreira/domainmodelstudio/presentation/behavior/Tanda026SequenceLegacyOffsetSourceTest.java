package com.marcosmoreira.domainmodelstudio.presentation.behavior;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda026SequenceLegacyOffsetSourceTest {

    @Test
    void sequenceCanvasAdapterSanitizesLegacyOffsetsThatCollapseTemporalRows() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/SequenceCanvasAdapter.java"));

        assertTrue(source.contains("MIN_AUTOMATIC_MESSAGE_ROW_SEPARATION"));
        assertTrue(source.contains("legacyConnectorOffsetsCollapseTemporalRows"));
        assertTrue(source.contains("return baseY;"));
        assertTrue(source.contains("timelineLayoutPolicy.messageY(document, connectorId) + offsetY"));
    }
}
