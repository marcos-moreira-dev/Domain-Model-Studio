package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class CanvasSpatialIndexTest {

    @Test void queryReturnsOnlyIntersectingEntriesWithoutDuplicatesAcrossCells() {
        CanvasSpatialIndex<String> index = CanvasSpatialIndex.build(List.of(
                new CanvasSpatialIndex.Entry<>("large", CanvasBounds.of(500, 500, 500, 500)),
                new CanvasSpatialIndex.Entry<>("near", CanvasBounds.of(20, 20, 80, 80)),
                new CanvasSpatialIndex.Entry<>("far", CanvasBounds.of(4_000, 4_000, 80, 80))));

        assertEquals(List.of("large", "near"), index.query(CanvasBounds.of(0, 0, 800, 800)));
        assertEquals(List.of(), index.query(CanvasBounds.of(2_000, 2_000, 100, 100)));
    }
}
