package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JavaToolchainMatcherTest {
    private final JavaToolchainMatcher matcher = new JavaToolchainMatcher();

    @Test
    void shouldMatchMavenVersionRangeAndOpaqueTokensExactly() {
        var toolchain = toolchain(21, "Eclipse Adoptium", "HotSpot",
                Map.of("version", "21", "vendor", "temurin", "purpose", "analysis"));
        var requirement = new JavaToolchainRequirement("[17,21]", "temurin", "", "", "", "",
                Map.of("vendor", "temurin", "purpose", "analysis"),
                JavaToolchainRequirementOrigin.MAVEN_STANDARD_TOOLCHAIN, List.of());

        assertTrue(matcher.match(toolchain, requirement).matches());
    }

    @Test
    void shouldRejectMavenOpaqueTokenMismatchEvenWhenFeatureVersionMatches() {
        var toolchain = toolchain(21, "Eclipse Adoptium", "HotSpot",
                Map.of("version", "21", "vendor", "temurin", "purpose", "compile"));
        var requirement = new JavaToolchainRequirement("21", "temurin", "", "", "", "",
                Map.of("vendor", "temurin", "purpose", "analysis"),
                JavaToolchainRequirementOrigin.MAVEN_STANDARD_TOOLCHAIN, List.of());

        assertFalse(matcher.match(toolchain, requirement).matches());
    }

    @Test
    void shouldMatchGradleKnownVendorAndJ9Implementation() {
        var toolchain = toolchain(21, "Eclipse Adoptium", "Eclipse OpenJ9 VM", Map.of());
        var requirement = new JavaToolchainRequirement("21", "known:ADOPTIUM", "J9", "", "", "",
                Map.of(), JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN, List.of());

        assertTrue(matcher.match(toolchain, requirement).matches());
    }

    @Test
    void shouldTreatGradleVendorSpecificAsAnyImplementationButKeepExactLanguageVersion() {
        var toolchain = toolchain(21, "Microsoft", "OpenJDK 64-Bit Server VM", Map.of());
        var requirement = new JavaToolchainRequirement("21", "contains:micro", "VENDOR_SPECIFIC", "", "", "",
                Map.of(), JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN, List.of());

        assertTrue(matcher.match(toolchain, requirement).matches());
        var wrongVersion = new JavaToolchainRequirement("17", "contains:micro", "VENDOR_SPECIFIC", "", "", "",
                Map.of(), JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN, List.of());
        assertFalse(matcher.match(toolchain, wrongVersion).matches());
    }



    @Test
    void shouldKeepMavenProvidedAliasesSeparateFromObservedJdkIdentity() {
        Path home = Path.of("build/test-jdk-observed").toAbsolutePath();
        var toolchain = new JavaToolchain("jdk-observed", home,
                home.resolve("bin/java"), home.resolve("bin/javac"), 21, "21.0.2+13",
                JavaToolchainOrigin.MAVEN_TOOLCHAINS, List.of("test"), false,
                "Eclipse Adoptium", "", "OpenJDK Runtime Environment", "HotSpot",
                Map.of("version", "21", "vendor", "temurin"),
                Map.of("version", "21.0.2", "vendor", "Eclipse Adoptium", "runtime.version", "21.0.2+13"),
                Set.of());
        var standard = new JavaToolchainRequirement("[21,22)", "temurin", "", "", "", "",
                Map.of("vendor", "temurin"), JavaToolchainRequirementOrigin.MAVEN_STANDARD_TOOLCHAIN, List.of());
        var select = new JavaToolchainRequirement("[21,22)", "Eclipse Adoptium", "", "", "21.0.2+13", "",
                Map.of(), List.of(), "IfMatch", JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN, List.of());

        assertTrue(matcher.match(toolchain, standard).matches());
        assertTrue(matcher.match(toolchain, select).matches());
    }

    @Test
    void shouldTreatMavenRuntimeVersionAsExactAndEnvAsMembership() {
        var toolchain = toolchain(21, "Microsoft", "HotSpot", Map.of("runtime.version", "21.0.2"),
                Set.of("JAVA_HOME", "TEAM_JDK"));
        var matching = new JavaToolchainRequirement("[17,21]", "Microsoft", "",
                "", "21.0.2", "TEAM_JDK", Map.of(), List.of(), "IfMatch",
                JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN, List.of());
        var wrongRuntime = new JavaToolchainRequirement("[17,21]", "Microsoft", "",
                "", "[21,22)", "TEAM_JDK", Map.of(), List.of(), "IfMatch",
                JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN, List.of());
        var missingEnv = new JavaToolchainRequirement("[17,21]", "Microsoft", "",
                "", "21.0.2", "MISSING_JDK", Map.of(), List.of(), "IfMatch",
                JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN, List.of());

        assertTrue(matcher.match(toolchain, matching).matches());
        assertFalse(matcher.match(toolchain, wrongRuntime).matches());
        assertFalse(matcher.match(toolchain, missingEnv).matches());
    }

    private static JavaToolchain toolchain(int feature, String vendor, String implementation,
                                           Map<String, String> tokens) {
        Path home = Path.of("build/test-jdk-" + feature).toAbsolutePath();
        return toolchain(feature, vendor, implementation, tokens, Set.of());
    }

    private static JavaToolchain toolchain(int feature, String vendor, String implementation,
                                           Map<String, String> tokens, Set<String> environments) {
        Path home = Path.of("build/test-jdk-" + feature).toAbsolutePath();
        return new JavaToolchain("jdk-" + feature + '-' + vendor.hashCode(), home,
                home.resolve("bin/java"), home.resolve("bin/javac"), feature, feature + ".0.2",
                JavaToolchainOrigin.UNKNOWN, List.of("test"), false,
                vendor, "", "OpenJDK Runtime Environment", implementation, tokens, environments);
    }
}
