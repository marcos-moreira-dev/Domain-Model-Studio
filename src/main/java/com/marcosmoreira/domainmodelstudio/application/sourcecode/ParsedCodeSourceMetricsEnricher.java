package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Añade métricas físicas del archivo fuente al modelo neutral sin inferir complejidad. */
public final class ParsedCodeSourceMetricsEnricher {

    public List<ParsedCodeType> enrich(List<ParsedCodeType> types, List<SourceFileCandidate> files) {
        List<ParsedCodeType> safeTypes = types == null ? List.of() : types;
        CandidateIndex index = CandidateIndex.from(files);
        Map<Path, Long> lineCountCache = new HashMap<>();
        return safeTypes.stream()
                .map(type -> enrichType(type, index, lineCountCache))
                .toList();
    }

    private ParsedCodeType enrichType(ParsedCodeType type, CandidateIndex index, Map<Path, Long> cache) {
        SourceFileCandidate source = index.find(type);
        if (source == null) {
            return type;
        }
        long lines = cache.computeIfAbsent(source.absolutePath().toAbsolutePath().normalize(), this::countPhysicalLines);
        if (lines < 0) {
            return type;
        }
        Map<String, String> metadata = new LinkedHashMap<>(type.metadata());
        metadata.put(ParsedCodeMetadataKeys.SOURCE_PHYSICAL_LINE_COUNT, Long.toString(lines));
        return new ParsedCodeType(
                type.id(), type.sourceRootId(), type.moduleId(), type.qualifiedName(), type.simpleName(), type.kind(),
                type.sourcePath(), type.packageName(), type.members(), type.annotations(), metadata,
                type.imports(), type.annotationDetails(), type.modifiers(), type.stereotypes(), type.frameworkFacets(),
                type.sourceSpan(), type.confidence());
    }

    private long countPhysicalLines(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            return -1L;
        }
        try (InputStream input = new BufferedInputStream(Files.newInputStream(file))) {
            long lines = 0L;
            boolean any = false;
            boolean pendingCr = false;
            boolean endedWithSeparator = false;
            int value;
            while ((value = input.read()) >= 0) {
                any = true;
                if (pendingCr) {
                    lines++;
                    pendingCr = false;
                    endedWithSeparator = true;
                    if (value == '\n') {
                        continue;
                    }
                }
                if (value == '\r') {
                    pendingCr = true;
                    endedWithSeparator = true;
                } else if (value == '\n') {
                    lines++;
                    endedWithSeparator = true;
                } else {
                    endedWithSeparator = false;
                }
            }
            if (pendingCr) {
                lines++;
                endedWithSeparator = true;
            }
            return any && !endedWithSeparator ? lines + 1L : lines;
        } catch (IOException exception) {
            return -1L;
        }
    }

    private record CandidateIndex(Map<String, SourceFileCandidate> relative, Map<String, SourceFileCandidate> absolute) {
        static CandidateIndex from(List<SourceFileCandidate> files) {
            Map<String, SourceFileCandidate> relative = new HashMap<>();
            Map<String, SourceFileCandidate> absolute = new HashMap<>();
            for (SourceFileCandidate file : files == null ? List.<SourceFileCandidate>of() : files) {
                relative.put(relativeKey(file.sourceRootId(), file.relativePath()), file);
                absolute.put(pathKey(file.absolutePath()), file);
            }
            return new CandidateIndex(relative, absolute);
        }

        SourceFileCandidate find(ParsedCodeType type) {
            SourceFileCandidate direct = byPath(type.sourceRootId(), type.sourcePath());
            if (direct != null) {
                return direct;
            }
            direct = byText(type.sourceRootId(), type.metadata().get(ParsedCodeMetadataKeys.SOURCE_PATH));
            if (direct != null) {
                return direct;
            }
            return byAbsoluteText(type.metadata().get(ParsedCodeMetadataKeys.ABSOLUTE_SOURCE_PATH));
        }

        private SourceFileCandidate byPath(String rootId, Path path) {
            if (path == null) {
                return null;
            }
            SourceFileCandidate candidate = path.isAbsolute() ? absolute.get(pathKey(path)) : null;
            return candidate == null ? relative.get(relativeKey(rootId, path)) : candidate;
        }

        private SourceFileCandidate byText(String rootId, String text) {
            try {
                return text == null || text.isBlank() ? null : byPath(rootId, Path.of(text));
            } catch (InvalidPathException exception) {
                return null;
            }
        }

        private SourceFileCandidate byAbsoluteText(String text) {
            try {
                return text == null || text.isBlank() ? null : absolute.get(pathKey(Path.of(text)));
            } catch (InvalidPathException exception) {
                return null;
            }
        }

        private static String relativeKey(String rootId, Path path) {
            return normalize(rootId) + "|" + pathKey(path);
        }

        private static String pathKey(Path path) {
            return path == null ? "" : path.normalize().toString().replace('\\', '/').toLowerCase(Locale.ROOT);
        }

        private static String normalize(String value) {
            return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        }
    }
}
