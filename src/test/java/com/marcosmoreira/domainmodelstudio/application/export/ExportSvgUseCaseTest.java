package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ExportSvgUseCaseTest {

    @Test
    void writesSvgFileAndAddsExtensionWhenMissing() throws Exception {
        ExportSvgUseCase useCase = new ExportSvgUseCase(project -> "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"100\" height=\"100\" viewBox=\"0 0 100 100\">\n  <metadata>generated-by=Domain Model Studio</metadata>\n</svg>\n");
        Path targetWithoutExtension = Files.createTempDirectory("dms-svg-test").resolve("diagram-export");

        Path exported = useCase.export(DiagramProject.blank("empty", "Empty"), targetWithoutExtension);

        assertTrue(Files.exists(targetWithoutExtension.resolveSibling("diagram-export.svg")));
        assertTrue(exported.endsWith("diagram-export.svg"));
    }
}
