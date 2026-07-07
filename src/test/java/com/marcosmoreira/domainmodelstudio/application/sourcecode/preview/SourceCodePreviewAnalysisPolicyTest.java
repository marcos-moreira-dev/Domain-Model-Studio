package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceCodePreviewAnalysisPolicyTest {

    @Test
    void smallRepositoryKeepsDeepPreview() {
        var decision = new SourceCodePreviewAnalysisPolicy(10, 4).decide(scan(SourceLanguage.JAVA, 3));

        assertTrue(decision.deepAnalysisAllowed());
    }

    @Test
    void largePythonRepositoryDefersDeepPreviewToConfirmedImport() {
        var decision = new SourceCodePreviewAnalysisPolicy(100, 4).decide(scan(SourceLanguage.PYTHON, 5));

        assertFalse(decision.deepAnalysisAllowed());
        assertTrue(decision.message().contains("Python"));
        assertTrue(decision.message().contains("una sola vez"));
    }

    @Test
    void largeRepositoryAvoidsDuplicatingFullParseBeforeConfirmation() {
        var decision = new SourceCodePreviewAnalysisPolicy(4, 4).decide(scan(SourceLanguage.JAVA, 5));

        assertFalse(decision.deepAnalysisAllowed());
        assertTrue(decision.message().contains("confirmar la importación"));
    }

    private static SourceScanResult scan(SourceLanguage language, int count) {
        Path rootPath = Path.of("repo").toAbsolutePath();
        SourceRoot root = new SourceRoot("main", "Main", rootPath, SourceRootKind.BACKEND, List.of());
        List<SourceFileCandidate> files = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            Path relative = Path.of("File" + index + extension(language));
            files.add(new SourceFileCandidate(rootPath.resolve(relative), relative, language, root.id()));
        }
        return new SourceScanResult(List.of(root), files, List.of(), List.of());
    }

    private static String extension(SourceLanguage language) {
        return language == SourceLanguage.PYTHON ? ".py" : ".java";
    }
}
