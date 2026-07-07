package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ParsedCodeSourceMetricsEnricherTest {

    @TempDir
    Path temp;

    @Test
    void shouldCountPhysicalLinesOnceAndAttachMetricToEveryTypeFromSameFile() throws Exception {
        Path source = temp.resolve("src/Demo.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, "package demo;\r\nclass Demo {\n}\r\n");

        SourceFileCandidate candidate = new SourceFileCandidate(
                source, Path.of("src/Demo.java"), SourceLanguage.JAVA, "root");
        ParsedCodeType first = type("demo.Demo", Path.of("src/Demo.java"));
        ParsedCodeType second = type("demo.Helper", Path.of("src/Demo.java"));

        List<ParsedCodeType> enriched = new ParsedCodeSourceMetricsEnricher()
                .enrich(List.of(first, second), List.of(candidate));

        assertEquals("3", enriched.get(0).metadata().get(ParsedCodeMetadataKeys.SOURCE_PHYSICAL_LINE_COUNT));
        assertEquals("3", enriched.get(1).metadata().get(ParsedCodeMetadataKeys.SOURCE_PHYSICAL_LINE_COUNT));
    }

    @Test
    void shouldLeaveTypeUntouchedWhenNoSourceFileCanBeResolved() {
        ParsedCodeType type = type("demo.Missing", Path.of("Missing.java"));

        ParsedCodeType enriched = new ParsedCodeSourceMetricsEnricher()
                .enrich(List.of(type), List.of())
                .getFirst();

        assertFalse(enriched.metadata().containsKey(ParsedCodeMetadataKeys.SOURCE_PHYSICAL_LINE_COUNT));
    }

    private ParsedCodeType type(String qualifiedName, Path sourcePath) {
        String simpleName = qualifiedName.substring(qualifiedName.lastIndexOf('.') + 1);
        return new ParsedCodeType(
                qualifiedName,
                "root",
                "module",
                qualifiedName,
                simpleName,
                ParsedCodeTypeKind.CLASS,
                sourcePath,
                "demo",
                List.of(),
                List.of(),
                Map.of());
    }
}
