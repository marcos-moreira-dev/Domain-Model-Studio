package com.marcosmoreira.domainmodelstudio.application.sourcecode.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceRepositorySessionTest {

    @Test
    void keepsNeutralModelAndDetectedFilesInMemoryUntilClosed() {
        Path rootPath = Path.of("build", "fixture-repository").toAbsolutePath().normalize();
        SourceRoot root = new SourceRoot(
                "main-java", "Main Java", rootPath.resolve("src/main/java"), SourceRootKind.SHARED,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
        SourceFileCandidate file = new SourceFileCandidate(
                root.path().resolve("demo/App.java"), Path.of("demo/App.java"), SourceLanguage.JAVA, root.id());
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(file), List.of(), List.of());
        ParsedCodeProject neutral = new ParsedCodeProject("fixture", List.of(), List.of(), List.of(), List.of(), List.of());
        SourceCodeParseOutcome outcome = new SourceCodeParseOutcome(
                neutral, List.of(), List.of(), List.of(), null, scan);

        SourceRepositorySession session = SourceRepositorySession.open(
                SourceCodeImportRequest.flexible(rootPath), outcome);

        assertTrue(session.isOpen());
        assertSame(neutral, session.neutralProject());
        assertEquals(List.of(root), session.sourceRoots());
        assertEquals(List.of(file), session.sourceFiles());
        assertEquals(rootPath, session.repositoryIdentity().rootPath());

        session.close();

        assertFalse(session.isOpen());
        assertTrue(session.parseOutcomeIfOpen().isEmpty());
        assertThrows(IllegalStateException.class, session::neutralProject);
    }
}
