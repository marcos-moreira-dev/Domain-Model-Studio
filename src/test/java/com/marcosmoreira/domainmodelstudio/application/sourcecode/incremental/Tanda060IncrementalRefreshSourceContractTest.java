package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda060IncrementalRefreshSourceContractTest {

    @Test
    void wiresWorkspaceManifestSelectiveCacheAndRefreshDiff() throws Exception {
        String parser = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/SourceCodeProjectParserUseCase.java");
        String factory = read("src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java");
        String refresh = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/refresh/RefreshSourceRepositoryFromCodeUseCase.java");
        String cache = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/incremental/InMemorySourceCodeIncrementalParseCache.java");

        assertTrue(parser.contains("incrementalParsingScope() == SourceCodeIncrementalParsingScope.FILE"));
        assertTrue(parser.contains("workspaceManifestFactory.create(scan)"));
        assertTrue(factory.contains("new Sha256SourceWorkspaceManifestFactory()"));
        assertTrue(refresh.contains("workspaceDiffer.compare"));
        assertTrue(cache.contains("pruneDeletedFileEntries(request)"));
        assertTrue(cache.contains("removeSupersededFileEntries"));
    }

    private String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }
}
