package com.marcosmoreira.domainmodelstudio.regression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Regresión de compatibilidad cruzada para monorepos profundos legacy/modernos. */
class Tanda040DeepMonorepoCompatibilityRegressionTest {
    @TempDir
    Path tempDir;

    @Test
    void discoversDeepRootsPrunesWorkspaceAggregatorsAndKeepsStablePathIds() throws Exception {
        createMixedMonorepo(tempDir);

        var result = new FileSystemSourceRootDetector().detect(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(5, result.sourceRoots().size());
        assertEquals(2, result.rootsFor(SourceLanguage.JAVA).size());
        assertEquals(2, result.rootsFor(SourceLanguage.TYPESCRIPT).size());
        assertEquals(1, result.rootsFor(SourceLanguage.PYTHON).size());

        var ids = result.sourceRoots().stream().map(root -> root.id()).collect(Collectors.toSet());
        assertTrue(ids.contains("services-billing-legacy-api-java"));
        assertTrue(ids.contains("services-billing-modern-api-java"));
        assertTrue(ids.contains("apps-admin-webapp-typescript"));
        assertTrue(ids.contains("packages-shared-contracts-typescript"));
        assertTrue(ids.contains("services-analytics-python-api-python"));
        assertFalse(ids.stream().anyMatch(id -> id.equals("root-java") || id.equals("root-typescript")),
                "Los descriptores agregadores sin código propio no deben convertirse en mega-roots.");
    }

    @Test
    void assignsEveryFileToTheMostSpecificNestedRootWithoutDuplicates() throws Exception {
        createMixedMonorepo(tempDir);

        var scan = new FileSystemSourceDirectoryScanner(new FileSystemSourceRootDetector())
                .scan(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(5, scan.files().size());
        Map<String, String> rootByFile = scan.files().stream().collect(Collectors.toMap(
                file -> file.absolutePath().getFileName().toString(),
                file -> file.sourceRootId()
        ));
        assertEquals("services-billing-legacy-api-java", rootByFile.get("LegacyBilling.java"));
        assertEquals("services-billing-modern-api-java", rootByFile.get("ModernBilling.java"));
        assertEquals("apps-admin-webapp-typescript", rootByFile.get("main.ts"));
        assertEquals("packages-shared-contracts-typescript", rootByFile.get("contract.ts"));
        assertEquals("services-analytics-python-api-python", rootByFile.get("service.py"));
    }

    @Test
    void preservesIndependentCompatibilityProfilesForLegacyAndModernModules() throws Exception {
        createMixedMonorepo(tempDir);

        var result = new DetectSourceCompatibilityProfilesUseCase(
                new FileSystemSourceRootDetector(),
                new FileSystemSourceCompatibilityProfileDetector()
        ).detect(SourceCodeImportRequest.flexible(tempDir));

        var profiles = result.profiles().stream().collect(Collectors.toMap(
                profile -> profile.sourceRootId(),
                Function.identity()
        ));
        assertEquals(5, profiles.size());
        assertEquals("8", profiles.get("services-billing-legacy-api-java").effectiveVersion("java").orElseThrow());
        assertEquals("21", profiles.get("services-billing-modern-api-java").effectiveVersion("java").orElseThrow());
        assertEquals("5.8.3", profiles.get("apps-admin-webapp-typescript")
                .effectiveVersion("typescript").orElseThrow());
        assertEquals("4.9.5", profiles.get("packages-shared-contracts-typescript")
                .effectiveVersion("typescript").orElseThrow());
        assertTrue(profiles.get("services-analytics-python-api-python")
                .effectiveVersion("python").orElseThrow().contains("3.12"));
    }

    @Test
    void discoversDeepLegacyDescriptorsAlongsideModernProjects() throws Exception {
        Path legacyJava = Files.createDirectories(tempDir.resolve("archive/enterprise/legacy-java/src/java/acme"));
        Files.writeString(tempDir.resolve("archive/enterprise/legacy-java/build.xml"), "<project />");
        Files.writeString(legacyJava.resolve("LegacyOrder.java"), "class LegacyOrder {}\n");

        Path legacyTs = Files.createDirectories(tempDir.resolve("archive/web/legacy-ui/src"));
        Files.writeString(tempDir.resolve("archive/web/legacy-ui/typings.json"), "{}\n");
        Files.writeString(legacyTs.resolve("legacy.ts"), "export class LegacyUi {}\n");

        Path legacyPy = Files.createDirectories(tempDir.resolve("archive/jobs/legacy-worker/pkg"));
        Files.writeString(tempDir.resolve("archive/jobs/legacy-worker/setup.py"), "from setuptools import setup\n");
        Files.writeString(legacyPy.resolve("worker.py"), "class Worker: pass\n");

        Path modernPy = Files.createDirectories(tempDir.resolve("apps/platform/modern-worker/src/worker"));
        Files.writeString(tempDir.resolve("apps/platform/modern-worker/pyproject.toml"),
                "[project]\nrequires-python = \">=3.12\"\n");
        Files.writeString(modernPy.resolve("service.py"), "class ModernWorker: pass\n");

        var result = new FileSystemSourceRootDetector().detect(SourceCodeImportRequest.flexible(tempDir));
        var ids = result.sourceRoots().stream().map(root -> root.id()).collect(Collectors.toSet());

        assertTrue(ids.contains("archive-enterprise-legacy-java-java"));
        assertTrue(ids.contains("archive-web-legacy-ui-typescript"));
        assertTrue(ids.contains("archive-jobs-legacy-worker-python"));
        assertTrue(ids.contains("apps-platform-modern-worker-python"));
    }

    private static void createMixedMonorepo(Path root) throws Exception {
        Files.writeString(root.resolve("package.json"), "{\"private\":true,\"workspaces\":[\"apps/*\",\"packages/*\"]}\n");
        Files.writeString(root.resolve("pom.xml"), "<project><modelVersion>4.0.0</modelVersion><packaging>pom</packaging></project>\n");

        Path legacyJava = Files.createDirectories(root.resolve("services/billing/legacy-api/src/main/java/acme"));
        Files.writeString(root.resolve("services/billing/legacy-api/pom.xml"),
                "<project><modelVersion>4.0.0</modelVersion><properties>"
                        + "<maven.compiler.release>8</maven.compiler.release></properties></project>\n");
        Files.writeString(legacyJava.resolve("LegacyBilling.java"), "class LegacyBilling {}\n");

        Path modernJava = Files.createDirectories(root.resolve("services/billing/modern-api/src/main/java/acme"));
        Files.writeString(root.resolve("services/billing/modern-api/pom.xml"),
                "<project><modelVersion>4.0.0</modelVersion><properties>"
                        + "<maven.compiler.release>21</maven.compiler.release></properties></project>\n");
        Files.writeString(modernJava.resolve("ModernBilling.java"), "class ModernBilling {}\n");

        Path admin = Files.createDirectories(root.resolve("apps/admin/webapp/src"));
        Files.writeString(root.resolve("apps/admin/webapp/package.json"),
                "{\"devDependencies\":{\"typescript\":\"5.8.3\"}}\n");
        Files.writeString(root.resolve("apps/admin/webapp/tsconfig.json"), "{\"compilerOptions\":{}}\n");
        Files.writeString(admin.resolve("main.ts"), "export class AdminApp {}\n");

        Path shared = Files.createDirectories(root.resolve("packages/shared/contracts/src"));
        Files.writeString(root.resolve("packages/shared/contracts/package.json"),
                "{\"devDependencies\":{\"typescript\":\"4.9.5\"}}\n");
        Files.writeString(shared.resolve("contract.ts"), "export interface Contract {}\n");

        Path python = Files.createDirectories(root.resolve("services/analytics/python-api/src/analytics"));
        Files.writeString(root.resolve("services/analytics/python-api/pyproject.toml"),
                "[project]\nrequires-python = \">=3.12\"\ndependencies = [\"fastapi==0.115.0\"]\n");
        Files.writeString(python.resolve("service.py"), "class AnalyticsService: pass\n");
    }
}
