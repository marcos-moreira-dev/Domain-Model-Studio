package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardia fuente para evitar que la regresión tri-lenguaje quede reducida a un fixture decorativo. */
class Tanda039FullStackRegressionSourceTest {
    private static final Path ROOT = Path.of("src/test/resources/source-import-corpus/fullstack-java-typescript-python");

    @Test
    void applicationWiringShouldKeepAllThreeLanguageBackendsAndTypeScriptFallback() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));

        assertTrue(source.contains("new JavaSourceCodeParserAdapter()"));
        assertTrue(source.contains("new PythonEngineContractSourceCodeParserAdapter()"));
        assertTrue(source.contains("new TypeScriptCompilerApiSourceCodeParserAdapter()"));
        assertTrue(source.contains("new TypeScriptSourceCodeParserAdapter()"));
    }

    @Test
    void corpusShouldExerciseMarkersProductionSourcesTestsAndCrossStackRoutes() throws IOException {
        assertTrue(Files.exists(ROOT.resolve("backend-java/pom.xml")));
        assertTrue(Files.exists(ROOT.resolve("frontend/package.json")));
        assertTrue(Files.exists(ROOT.resolve("frontend/tsconfig.json")));
        assertTrue(Files.exists(ROOT.resolve("python-service/pyproject.toml")));

        String javaController = Files.readString(ROOT.resolve(
                "backend-java/src/main/java/com/acme/orders/OrderController.java"));
        String tsClient = Files.readString(ROOT.resolve(
                "frontend/src/app/orders/order-api.service.ts"));
        String pythonService = Files.readString(ROOT.resolve(
                "python-service/billing/services.py"));

        assertTrue(javaController.contains("@RequestMapping(\"/api/orders\")"));
        assertTrue(tsClient.contains("'/api/orders'"));
        assertTrue(pythonService.contains("from .repositories import BillingRepository"));
        assertTrue(pythonService.contains("class OrderService"),
                "La colisión simple Java/Python es parte deliberada de la regresión.");

        assertTrue(Files.exists(ROOT.resolve(
                "backend-java/src/test/java/com/acme/orders/OrderControllerTest.java")));
        assertTrue(Files.exists(ROOT.resolve(
                "frontend/src/app/orders/order-api.service.spec.ts")));
        assertTrue(Files.exists(ROOT.resolve(
                "python-service/tests/test_billing_service.py")));
    }
}
