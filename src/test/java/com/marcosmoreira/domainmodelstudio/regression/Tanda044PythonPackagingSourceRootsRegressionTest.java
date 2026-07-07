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
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Regresión Tanda 044 para packaging Python, src layouts y namespace packages. */
class Tanda044PythonPackagingSourceRootsRegressionTest {
    @TempDir
    Path tempDir;

    @Test
    void srcLayoutBecomesImportRootWithoutBreakingHistoricalModuleId() throws Exception {
        Files.writeString(tempDir.resolve("pyproject.toml"), """
                [project]
                name = "acme"
                requires-python = ">=3.12"

                [tool.setuptools]
                package-dir = {"" = "src"}
                """);
        Path models = Files.createDirectories(tempDir.resolve("src/acme/orders"));
        Files.writeString(models.resolve("models.py"), "class Order: pass\n");
        // PEP 420: deliberadamente no se crean __init__.py.

        var detector = new FileSystemSourceRootDetector();
        var result = detector.detect(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(1, result.rootsFor(SourceLanguage.PYTHON).size());
        var root = result.rootsFor(SourceLanguage.PYTHON).getFirst();
        assertEquals("root-python", root.id(), "Corregir project/src no debe invalidar el ID histórico del módulo.");
        assertEquals(tempDir.resolve("src").toAbsolutePath().normalize(), root.path());

        var scan = new FileSystemSourceDirectoryScanner(detector).scan(SourceCodeImportRequest.flexible(tempDir));
        assertEquals(Path.of("acme/orders/models.py"), scan.files().getFirst().relativePath());
        assertFalse(scan.files().getFirst().relativePath().startsWith("src"),
                "El prefijo físico src no puede contaminar el nombre de módulo Python.");
    }

    @Test
    void poetryCanDeclareMultipleIndependentImportRoots() throws Exception {
        Files.writeString(tempDir.resolve("pyproject.toml"), """
                [tool.poetry]
                name = "multi-root"
                packages = [
                  { include = "alpha", from = "python-a" },
                  { include = "beta", from = "python-b" }
                ]
                """);
        Path alpha = Files.createDirectories(tempDir.resolve("python-a/alpha"));
        Path beta = Files.createDirectories(tempDir.resolve("python-b/beta"));
        Files.writeString(alpha.resolve("service.py"), "class AlphaService: pass\n");
        Files.writeString(beta.resolve("service.py"), "class BetaService: pass\n");

        var result = new FileSystemSourceRootDetector().detect(SourceCodeImportRequest.flexible(tempDir));
        Set<Path> paths = result.rootsFor(SourceLanguage.PYTHON).stream()
                .map(root -> root.path().toAbsolutePath().normalize())
                .collect(Collectors.toSet());

        assertEquals(Set.of(
                tempDir.resolve("python-a").toAbsolutePath().normalize(),
                tempDir.resolve("python-b").toAbsolutePath().normalize()), paths);
        assertEquals(2L, result.rootsFor(SourceLanguage.PYTHON).stream().map(root -> root.id()).distinct().count());
    }

    @Test
    void setupCfgLegacyPackageDirIsAnImportRoot() throws Exception {
        Files.writeString(tempDir.resolve("setup.cfg"), """
                [metadata]
                name = legacy
                [options]
                package_dir =
                    = lib
                python_requires = >=3.10
                """);
        Path pkg = Files.createDirectories(tempDir.resolve("lib/legacy_pkg"));
        Files.writeString(pkg.resolve("worker.py"), "class Worker: pass\n");

        var result = new FileSystemSourceRootDetector().detect(SourceCodeImportRequest.flexible(tempDir));
        assertEquals(1, result.rootsFor(SourceLanguage.PYTHON).size());
        assertEquals(tempDir.resolve("lib").toAbsolutePath().normalize(),
                result.rootsFor(SourceLanguage.PYTHON).getFirst().path());
    }

    @Test
    void setupPyLegacyPackageDirIsAnImportRootWithoutExecutingSetupScript() throws Exception {
        Files.writeString(tempDir.resolve("setup.py"), """
                from setuptools import setup
                setup(name="legacy-setup-py", package_dir={"": "src_py"})
                """);
        Path pkg = Files.createDirectories(tempDir.resolve("src_py/legacy_setup_py"));
        Files.writeString(pkg.resolve("service.py"), "class LegacyService: pass\n");

        var result = new FileSystemSourceRootDetector().detect(SourceCodeImportRequest.flexible(tempDir));
        assertTrue(result.rootsFor(SourceLanguage.PYTHON).stream()
                        .anyMatch(root -> tempDir.resolve("src_py").toAbsolutePath().normalize().equals(root.path())),
                "package_dir de setup.py debe producir una raíz importable sin ejecutar el script.");
    }

    @Test
    void derivedSrcRootStillReadsCompatibilityFromParentDescriptor() throws Exception {
        Files.writeString(tempDir.resolve("pyproject.toml"), """
                [project]
                name = "acme"
                requires-python = ">=3.12"
                dependencies = ["django==5.2"]
                """);
        Path pkg = Files.createDirectories(tempDir.resolve("src/acme"));
        Files.writeString(pkg.resolve("app.py"), "class App: pass\n");

        var result = new DetectSourceCompatibilityProfilesUseCase(
                new FileSystemSourceRootDetector(),
                new FileSystemSourceCompatibilityProfileDetector())
                .detect(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(1, result.profiles().size());
        var profile = result.profiles().getFirst();
        assertTrue(profile.effectiveVersion("python").orElseThrow().contains("3.12"));
        assertTrue(profile.effectiveVersion("django").orElseThrow().contains("5.2"));
    }
}
