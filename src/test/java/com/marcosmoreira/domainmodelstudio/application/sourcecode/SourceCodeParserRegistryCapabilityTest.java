package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceCodeParserRegistryCapabilityTest {

    @Test
    void shouldPreferFullBackendOverPartialBackendForSameLanguageVersion() {
        SourceCodeParserPort partial = parser("partial", SourceCodeParserCapabilityLevel.PARTIAL);
        SourceCodeParserPort full = parser("full", SourceCodeParserCapabilityLevel.FULL);
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(partial, full));

        var selection = registry.selectionFor(SourceLanguage.JAVA,
                SourceLanguageVersion.hinted(SourceLanguage.JAVA, "17")).orElseThrow();

        assertEquals("full", selection.capability().backend().id());
        assertEquals(SourceCodeParserCapabilityLevel.FULL, selection.capability().level());
    }

    @Test
    void capabilityMatrixShouldExposeRegisteredBackendsWithoutInventingPythonSupport() {
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(
                parser("java", SourceCodeParserCapabilityLevel.FULL),
                parserForLanguage("typescript", SourceLanguage.TYPESCRIPT, SourceCodeParserCapabilityLevel.PARTIAL)));

        var matrix = registry.capabilityMatrix(List.of(
                SourceLanguageVersion.hinted(SourceLanguage.JAVA, "21"),
                SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "6.0"),
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12")));

        assertTrue(matrix.bestFor(SourceLanguage.JAVA).isPresent());
        assertTrue(matrix.bestFor(SourceLanguage.TYPESCRIPT).isPresent());
        assertTrue(matrix.forLanguage(SourceLanguage.PYTHON).isEmpty(),
                "La matriz no debe fingir un backend Python antes de implementarlo.");
    }

    private SourceCodeParserPort parser(String id, SourceCodeParserCapabilityLevel level) {
        return parserForLanguage(id, SourceLanguage.JAVA, level);
    }

    private SourceCodeParserPort parserForLanguage(String id, SourceLanguage language,
                                                   SourceCodeParserCapabilityLevel level) {
        return new SourceCodeParserPort() {
            @Override
            public boolean supports(SourceLanguage candidate, SourceLanguageVersion version) {
                return candidate == language;
            }

            @Override
            public SourceCodeParserBackendDescriptor backendDescriptor() {
                return new SourceCodeParserBackendDescriptor(id, id, "1", "", language);
            }

            @Override
            public SourceCodeParserCapability capabilityFor(SourceLanguage candidate, SourceLanguageVersion version) {
                if (candidate != language) {
                    return new SourceCodeParserCapability(backendDescriptor(), version,
                            SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false, List.of());
                }
                return new SourceCodeParserCapability(backendDescriptor(), version, level,
                        version.versionHint(), level == SourceCodeParserCapabilityLevel.FULL, List.of());
            }

            @Override
            public ParsedCodeProject parse(SourceCodeParseRequest request) {
                return new ParsedCodeProject("test", List.of(), List.of(), List.of(), List.of(), List.of());
            }
        };
    }
}
