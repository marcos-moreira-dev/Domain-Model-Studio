package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContainerAtomicMoveSourceTest {
    @Test void containedChildrenMoveThroughTheAtomicLayoutPrimitive() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/ContainerAutoExpansionPolicy.java"));
        assertTrue(source.contains("activeLayout().moveNodesBy(Set.copyOf(nodeIds), deltaX, deltaY)"));
    }
}
