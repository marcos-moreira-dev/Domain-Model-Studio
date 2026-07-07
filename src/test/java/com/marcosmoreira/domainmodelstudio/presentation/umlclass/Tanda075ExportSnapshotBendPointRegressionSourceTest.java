package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda075ExportSnapshotBendPointRegressionSourceTest {

    @Test
    void previewBoundsShouldIterateConnectorBendPointsWithTheirRealDomainType() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassVisualExportSnapshotBuilder.java"));

        assertTrue(source.contains("import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;"));
        assertTrue(source.contains("for (BendPoint point : connector.bendPoints())"));
        assertFalse(source.contains("for (DiagramPoint point : connector.bendPoints())"));
    }
}
