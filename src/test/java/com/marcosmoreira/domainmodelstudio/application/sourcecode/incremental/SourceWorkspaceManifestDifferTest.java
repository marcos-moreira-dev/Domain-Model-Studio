package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceWorkspaceManifestDifferTest {

    @Test
    void detectsAddedModifiedDeletedAndUnchangedFiles() {
        SourceWorkspaceManifest before = manifest(
                file("A.java", "aa"), file("B.java", "bb"), file("Old.java", "cc"));
        SourceWorkspaceManifest after = manifest(
                file("A.java", "aa"), file("B.java", "changed"), file("New.java", "dd"));

        SourceWorkspaceChangeSet changes = new SourceWorkspaceManifestDiffer().compare(before, after);

        assertEquals(List.of("New.java"), changes.addedFiles());
        assertEquals(List.of("B.java"), changes.modifiedFiles());
        assertEquals(List.of("Old.java"), changes.deletedFiles());
        assertEquals(List.of("A.java"), changes.unchangedFiles());
        assertEquals(3, changes.changedFileCount());
        assertTrue(changes.hasChanges());
    }

    private SourceWorkspaceManifest manifest(SourceWorkspaceFileFingerprint... files) {
        return new SourceWorkspaceManifest("1", List.of(files));
    }

    private SourceWorkspaceFileFingerprint file(String path, String hash) {
        return new SourceWorkspaceFileFingerprint("root", path, SourceLanguage.JAVA, 1L, hash);
    }
}
