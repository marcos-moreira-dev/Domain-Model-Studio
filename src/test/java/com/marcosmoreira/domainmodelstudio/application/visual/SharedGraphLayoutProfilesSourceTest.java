package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SharedGraphLayoutProfilesSourceTest {

    @Test void logicalAndFreeGraphsUseTheSameMathematicalEngineWithDifferentProfiles() throws Exception {
        String logical = read("LogicalBusinessGraphLayoutPolicy.java");
        String free = read("FreeGraphLayoutPolicy.java");
        String generator = read("DefaultVisualLayoutGenerator.java");

        assertTrue(logical.contains("SharedGraphLayoutEngine"));
        assertTrue(logical.contains("semanticLane"));
        assertTrue(logical.contains("relationWeight"));
        assertTrue(free.contains("SharedGraphLayoutEngine"));
        assertTrue(free.contains("GraphLayoutRequest.Mode.ORGANIC"));
        assertTrue(free.contains("GraphLayoutRequest.Mode.HIERARCHICAL"));
        assertTrue(generator.contains("node.hasPackedCoordinates()"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/" + name));
    }
}
