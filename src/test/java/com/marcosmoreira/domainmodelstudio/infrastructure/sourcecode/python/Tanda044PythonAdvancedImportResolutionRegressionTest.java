package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Regresión de aliases, imports relativos multinivel y nombres duplicados Python. */
class Tanda044PythonAdvancedImportResolutionRegressionTest {
    @TempDir
    Path tempDir;

    @Test
    void moduleBindingsResolveQualifiedReferencesEvenWithDuplicateSimpleNames() throws Exception {
        Files.writeString(tempDir.resolve("pyproject.toml"), "[project]\nname='alias-demo'\nrequires-python='>=3.12'\n");
        Path orders = Files.createDirectories(tempDir.resolve("src/acme/orders"));
        Path services = Files.createDirectories(tempDir.resolve("src/acme/services"));
        Path other = Files.createDirectories(tempDir.resolve("src/other"));
        Files.writeString(orders.resolve("models.py"), "class Order: pass\nclass User: pass\n");
        Files.writeString(other.resolve("models.py"), "class Order: pass\nclass User: pass\n");
        Files.writeString(services.resolve("order_service.py"), """
                from ..orders import models
                import acme.orders.models as model_types

                class OrderService:
                    primary: models.Order
                    owner: model_types.User
                """);

        var detector = new FileSystemSourceRootDetector();
        var scan = new FileSystemSourceDirectoryScanner(detector).scan(SourceCodeImportRequest.flexible(tempDir));
        var root = scan.rootsFor(SourceLanguage.PYTHON).getFirst();
        var parser = new PythonEngineContractSourceCodeParserAdapter();
        Assumptions.assumeTrue(parser.supports(SourceLanguage.PYTHON,
                SourceLanguageVersion.flexible(SourceLanguage.PYTHON)),
                "Requiere runtime Python soportado.");

        var project = new ParsedCodeProjectNormalizer().normalize(parser.parse(new SourceCodeParseRequest(
                root,
                SourceLanguageVersion.flexible(SourceLanguage.PYTHON),
                scan.filesForRoot(root.id()))));

        var service = project.types().stream()
                .filter(type -> type.qualifiedName().equals("acme.services.order_service.OrderService"))
                .findFirst().orElseThrow();

        var order = project.relations().stream()
                .filter(relation -> relation.sourceTypeId().equals(service.id()))
                .filter(relation -> relation.targetTypeName().equals("Order"))
                .findFirst().orElseThrow();
        assertEquals("python:acme.orders.models.Order",
                order.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertEquals("qualified-import-alias",
                order.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY));

        var user = project.relations().stream()
                .filter(relation -> relation.sourceTypeId().equals(service.id()))
                .filter(relation -> relation.targetTypeName().equals("User"))
                .findFirst().orElseThrow();
        assertEquals("python:acme.orders.models.User",
                user.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertEquals("qualified-import-alias",
                user.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY));

        assertTrue(service.imports().stream().anyMatch(item -> item.alias().equals("models")));
        assertTrue(service.imports().stream().anyMatch(item -> item.alias().equals("model_types")));
    }
}
