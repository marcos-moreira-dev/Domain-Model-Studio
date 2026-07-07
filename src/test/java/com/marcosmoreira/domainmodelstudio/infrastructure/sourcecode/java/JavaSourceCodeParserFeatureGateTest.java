package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModifier;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaSourceCodeParserFeatureGateTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldPreserveSealedModifierAndPermitsClause() throws Exception {
        Path source = Files.writeString(tempDir.resolve("Pago.java"), """
                package demo;
                public sealed interface Pago permits PagoTarjeta, PagoEfectivo {}
                final class PagoTarjeta implements Pago {}
                final class PagoEfectivo implements Pago {}
                """);
        var version = SourceLanguageVersion.hinted(SourceLanguage.JAVA, "17");
        var root = new SourceRoot("backend", "Backend", tempDir, SourceRootKind.BACKEND, List.of(version));
        var request = new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(source, Path.of("Pago.java"), SourceLanguage.JAVA, root.id())));

        var result = new JavaSourceCodeParserAdapter().parse(request);
        var pago = result.types().stream().filter(type -> type.qualifiedName().equals("demo.Pago")).findFirst().orElseThrow();

        assertEquals(ParsedCodeModifier.SEALED,
                pago.modifiers().stream().filter(modifier -> modifier == ParsedCodeModifier.SEALED).findFirst().orElseThrow());
        assertEquals("PagoTarjeta,PagoEfectivo", pago.metadata().get("permitsTypes"));
        assertTrue(result.warnings().isEmpty(), () -> "Warnings inesperados: " + result.warnings());
    }
}
