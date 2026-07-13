package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LogicalBusinessGraphIslandIntegrationSourceTest {
    @Test void logicalPolicyUsesSpecializedIslandsWhileFreeGraphKeepsSharedProfile() throws Exception {
        String logical = read("LogicalBusinessGraphLayoutPolicy.java");
        String islandEngine = read("LogicalBusinessGraphIslandLayoutEngine.java");
        String free = read("FreeGraphLayoutPolicy.java");
        assertTrue(logical.contains("LogicalBusinessGraphIslandLayoutEngine"));
        assertTrue(islandEngine.contains("layoutWithoutProgress"));
        assertTrue(islandEngine.contains("Empaquetando islas funcionales"));
        assertTrue(free.contains("SharedGraphLayoutEngine"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/visual", name));
    }
}
