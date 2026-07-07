package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class PythonAnalysisRequestTest {

    @Test
    void rejectsFilesOutsideSourceRoot() {
        Path root = Path.of("project").toAbsolutePath();
        Path outside = root.getParent().resolve("outside.py");

        assertThrows(IllegalArgumentException.class, () -> new PythonAnalysisRequest(
                "req", root,
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12"),
                List.of(new PythonAnalysisFile(outside, Path.of("outside.py"), 10)),
                PythonEngineLimits.defaults()));
    }

    @Test
    void rejectsTotalSourceBytesBeyondDeclaredLimit() {
        Path root = Path.of("project").toAbsolutePath();
        var files = List.of(new PythonAnalysisFile(root.resolve("a.py"), Path.of("a.py"), 11));

        assertThrows(IllegalArgumentException.class, () -> new PythonAnalysisRequest(
                "req", root,
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12"),
                files,
                new PythonEngineLimits(10, 10, 100)));
    }
}
