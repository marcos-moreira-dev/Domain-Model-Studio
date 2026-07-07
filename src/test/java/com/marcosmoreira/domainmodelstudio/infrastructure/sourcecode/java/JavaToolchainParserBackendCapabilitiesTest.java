package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainMatcher;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainOrigin;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirement;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirementOrigin;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirementResolution;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;

class JavaToolchainParserBackendCapabilitiesTest {
    @Test
    void shouldSelectExternalJdkAsFullBackendWhenWorkerAndReleaseAreReal() {
        var external = JavaExternalToolchainParserIntegrationTest.currentToolchain(false);
        var externalParser = new JavaExternalToolchainParser();
        var capabilities = new JavaToolchainParserBackendCapabilities(root -> List.of(external), externalParser,
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Math.min(Runtime.version().feature(), 21)));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(
                SourceLanguage.JAVA, requested));

        assertEquals(SourceCodeParserCapabilityLevel.FULL, selection.capability().level());
        assertTrue(selection.externalWorker());
        assertTrue(selection.capability().syntaxVersionEnforced());
        assertTrue(selection.capability().backend().id().contains(external.id()));
    }

    @Test
    void shouldPreferCurrentRuntimeWhenBothBackendsAreFull() {
        var current = JavaExternalToolchainParserIntegrationTest.currentToolchain(true);
        var external = JavaExternalToolchainParserIntegrationTest.currentToolchain(false);
        var externalParser = new JavaExternalToolchainParser();
        var capabilities = new JavaToolchainParserBackendCapabilities(root -> List.of(external, current), externalParser,
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(
                SourceLanguage.JAVA, requested));

        assertTrue(selection.toolchain().currentRuntime());
        assertTrue(!selection.externalWorker());
    }
    @Test
    void shouldSelectExternalJdkWhenProjectRequirementRejectsCurrentRuntimeVendor() {
        var current = toolchain("current-oracle", true, "Oracle Corporation", "OpenJDK 64-Bit Server VM");
        var external = toolchain("external-adoptium", false, "Eclipse Adoptium", "OpenJDK 64-Bit Server VM");
        var requirement = new JavaToolchainRequirement(
                Integer.toString(Runtime.version().feature()), "known:ADOPTIUM", "VENDOR_SPECIFIC",
                "", "", "", Map.of(), JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN,
                List.of("build.gradle.kts#java.toolchain"));
        var capabilities = new JavaToolchainParserBackendCapabilities(
                root -> List.of(current, external),
                root -> new JavaToolchainRequirementResolution(requirement, List.of()),
                new JavaToolchainMatcher(), new JavaExternalToolchainParser(),
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));
        var root = new SourceRoot("java", "Java", Path.of("."), SourceRootKind.BACKEND, List.of(requested));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.of(
                SourceLanguage.JAVA, requested, root, null));

        assertEquals("external-adoptium", selection.toolchain().id());
        assertTrue(selection.externalWorker());
        assertTrue(selection.capability().findings().stream()
                .anyMatch(value -> value.contains("Requirement de proyecto aplicado")));
    }

    @Test
    void shouldRejectAllJdksWhenExactProjectRequirementHasNoMatch() {
        var current = toolchain("current-oracle", true, "Oracle Corporation", "OpenJDK 64-Bit Server VM");
        var requirement = new JavaToolchainRequirement(
                Integer.toString(Runtime.version().feature()), "known:MICROSOFT", "VENDOR_SPECIFIC",
                "", "", "", Map.of(), JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN,
                List.of("build.gradle.kts#java.toolchain"));
        var capabilities = new JavaToolchainParserBackendCapabilities(
                root -> List.of(current),
                root -> new JavaToolchainRequirementResolution(requirement, List.of()),
                new JavaToolchainMatcher(), new JavaExternalToolchainParser(),
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(
                SourceLanguage.JAVA, requested));

        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED, selection.capability().level());
        assertTrue(selection.capability().findings().stream()
                .anyMatch(value -> value.contains("no satisface el requirement declarativo")));
    }

    @Test
    void shouldDowngradeFullToPartialWhenDeclarativeSelectionIsAmbiguous() {
        var current = toolchain("current", true, "Eclipse Adoptium", "OpenJDK 64-Bit Server VM");
        var capabilities = new JavaToolchainParserBackendCapabilities(
                root -> List.of(current),
                root -> new JavaToolchainRequirementResolution(null,
                        List.of("Maven y Gradle expresan requirements distintos.")),
                new JavaToolchainMatcher(), new JavaExternalToolchainParser(),
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(
                SourceLanguage.JAVA, requested));

        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, selection.capability().level());
        assertTrue(selection.capability().findings().stream().anyMatch(value -> value.contains("ambigua")));
    }


    @Test
    void shouldHonorMavenIfMatchBeforeConfiguredComparator() {
        var current = toolchain("current-microsoft", true, "Microsoft", "OpenJDK 64-Bit Server VM");
        var external = toolchain("external-azul", false, "Azul", "OpenJDK 64-Bit Server VM");
        var requirement = new JavaToolchainRequirement(
                Integer.toString(Runtime.version().feature()), "", "", "", "", "", Map.of(),
                List.of("vendor"), "IfMatch", JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN,
                List.of("pom.xml#select-jdk-toolchain"));
        var capabilities = new JavaToolchainParserBackendCapabilities(
                root -> List.of(external, current),
                root -> new JavaToolchainRequirementResolution(requirement, List.of()),
                new JavaToolchainMatcher(), new JavaExternalToolchainParser(),
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(
                SourceLanguage.JAVA, requested));

        assertEquals("current-microsoft", selection.toolchain().id());
        assertTrue(selection.toolchain().currentRuntime());
    }

    @Test
    void shouldHonorMavenComparatorWhenUseJdkNever() {
        var microsoft = toolchain("external-microsoft", false, "Microsoft", "OpenJDK 64-Bit Server VM");
        var azul = toolchain("external-azul", false, "Azul", "OpenJDK 64-Bit Server VM");
        var requirement = new JavaToolchainRequirement(
                Integer.toString(Runtime.version().feature()), "", "", "", "", "", Map.of(),
                List.of("vendor"), "Never", JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN,
                List.of("pom.xml#select-jdk-toolchain"));
        var capabilities = new JavaToolchainParserBackendCapabilities(
                root -> List.of(microsoft, azul),
                root -> new JavaToolchainRequirementResolution(requirement, List.of()),
                new JavaToolchainMatcher(), new JavaExternalToolchainParser(),
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(
                SourceLanguage.JAVA, requested));

        assertEquals("external-azul", selection.toolchain().id());
        assertTrue(selection.externalWorker());
    }

    private static JavaToolchain toolchain(String id, boolean current, String vendor, String implementation) {
        Path home = Path.of(System.getProperty("java.home")).toAbsolutePath().normalize();
        String suffix = System.getProperty("os.name", "").toLowerCase().contains("win") ? ".exe" : "";
        return new JavaToolchain(id, home, home.resolve("bin/java" + suffix), home.resolve("bin/javac" + suffix),
                Runtime.version().feature(), System.getProperty("java.version"),
                JavaToolchainOrigin.EXPLICIT_CONFIGURATION, List.of("test"), current,
                vendor, "", "OpenJDK Runtime Environment", implementation, Map.of());
    }

}
