package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import org.junit.jupiter.api.Test;

class Tanda067SourceImportProgressTest {

    @Test
    void stagesShouldBeMonotonicAndCoverThePublishedPipeline() {
        SourceCodeImportStage[] stages = SourceCodeImportStage.values();
        assertEquals(8, stages.length);
        double previous = -1.0;
        for (SourceCodeImportStage stage : stages) {
            assertTrue(stage.progress() > previous, "El progreso debe avanzar de forma monótona.");
            previous = stage.progress();
        }
        assertEquals(SourceCodeImportStage.DISCOVERING_SOURCES, stages[0]);
        assertEquals(SourceCodeImportStage.PUBLISHING_RENDER, stages[stages.length - 1]);
    }

    @Test
    void reporterShouldPublishStructuredProgressAndHonorInterruption() {
        List<SourceCodeImportProgress> progress = new ArrayList<>();
        SourceCodeImportPhaseReporter reporter = SourceCodeImportPhaseReporter.start(ignored -> { }, progress::add);
        reporter.stage(SourceCodeImportStage.ANALYZING_CODE, "Analizando 10 archivos");
        assertEquals(SourceCodeImportStage.ANALYZING_CODE, progress.getFirst().stage());

        Thread.currentThread().interrupt();
        try {
            assertThrows(CancellationException.class, () -> reporter.progress("siguiente lote"));
        } finally {
            Thread.interrupted();
        }
    }
}
