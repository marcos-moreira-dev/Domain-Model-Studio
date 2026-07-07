package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FileSystemSourceTechnologyInventoryTest {
    @TempDir Path temp;

    @Test
    void inventoriesAllPackageDependenciesAndFlagsUnknownDecoratorDsl() throws Exception {
        Files.writeString(temp.resolve("package.json"), """
                {"dependencies":{"@angular/core":"21.0.0","rxjs":"7.8.2","custom-orm-x":"1.2.3"},
                 "devDependencies":{"typescript":"5.9.2"}}
                """);
        Path source = temp.resolve("model.ts");
        Files.writeString(source, """
                import { Entity } from 'custom-orm-x';
                @Entity()
                export class Customer {}
                """);
        SourceRoot root = new SourceRoot("frontend", "Frontend", temp, SourceRootKind.FRONTEND,
                List.of(new SourceLanguageVersion(SourceLanguage.TYPESCRIPT, "5.9.2", false)));
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(
                new SourceFileCandidate(source.toAbsolutePath(), Path.of("model.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());

        SourceTechnologyInventory inventory = new FileSystemSourceTechnologyInventory()
                .detect(SourceCodeImportRequest.flexible(temp), scan);

        assertTrue(inventory.technologies().stream().anyMatch(t -> t.technologyId().equals("angular-core")));
        assertTrue(inventory.technologies().stream().anyMatch(t -> t.technologyId().equals("rxjs")));
        DetectedSourceTechnology custom = inventory.technologies().stream()
                .filter(t -> t.technologyId().equals("custom-orm-x"))
                .findFirst().orElseThrow();
        assertTrue(custom.potentialStructuralImpact());
        assertTrue(custom.evidence().stream()
                .anyMatch(e -> e.kind() == SourceTechnologyEvidenceKind.STRUCTURAL_SIGNAL));
    }

    @Test
    void utilityDependencyDoesNotRaiseStructuralAlarmByNameAlone() throws Exception {
        Files.writeString(temp.resolve("package.json"), "{" +
                "\"dependencies\":{\"rxjs\":\"7.8.2\"}}" );
        SourceRoot root = new SourceRoot("frontend", "Frontend", temp, SourceRootKind.FRONTEND,
                List.of(new SourceLanguageVersion(SourceLanguage.TYPESCRIPT, "", false)));
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(), List.of(), List.of());

        DetectedSourceTechnology rxjs = new FileSystemSourceTechnologyInventory()
                .detect(SourceCodeImportRequest.flexible(temp), scan)
                .technologies().stream().filter(t -> t.technologyId().equals("rxjs"))
                .findFirst().orElseThrow();

        assertFalse(rxjs.potentialStructuralImpact());
    }
}
