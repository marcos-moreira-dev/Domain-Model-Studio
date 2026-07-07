package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultExecutableSemanticPluginRuntimeFactory;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.JavacTask;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;

/** Motor común para parsear lotes Java con un {@link JavaCompiler} concreto. */
final class JavaJavacBatchParser {
    private static final JavaAstSemanticPluginPipeline SEMANTIC_PLUGINS = new JavaAstSemanticPluginPipeline(
            new DefaultExecutableSemanticPluginRuntimeFactory().create()
                    .plugins(JavaAstSemanticPlugin.class, SourceLanguage.JAVA));

    private JavaJavacBatchParser() {}

    static ParsedCodeProject parse(SourceRoot sourceRoot,
                                   List<SourceFileCandidate> javaFiles,
                                   JavaCompiler compiler,
                                   List<String> options,
                                   Consumer<String> progress) {
        Map<String, ParsedCodeModule> modules = new LinkedHashMap<>();
        List<ParsedCodeType> types = new ArrayList<>();
        List<ParsedCodeRelation> relations = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (javaFiles == null || javaFiles.isEmpty()) {
            return empty(sourceRoot, warnings);
        }
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        Map<Path, SourceFileCandidate> candidatesByPath = candidatesByPath(javaFiles);
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, Locale.ROOT,
                StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> sourceObjects = fileManager.getJavaFileObjectsFromPaths(
                    javaFiles.stream().map(SourceFileCandidate::absolutePath).toList());
            JavacTask task = (JavacTask) compiler.getTask(null, fileManager, diagnostics,
                    options == null ? List.of("-proc:none", "-Xlint:none") : options, null, sourceObjects);
            int index = 0;
            for (CompilationUnitTree unit : task.parse()) {
                SourceFileCandidate file = candidateFor(unit, candidatesByPath, javaFiles);
                index++;
                if (progress != null) {
                    progress.accept("Procesando Java " + index + "/" + javaFiles.size()
                            + ": " + displayPath(file, unit));
                }
                JavaAstModelExtractor.Extraction extraction = new JavaAstModelExtractor(sourceRoot, file, unit, SEMANTIC_PLUGINS).extract();
                extraction.modules().forEach(module -> modules.putIfAbsent(module.id(), module));
                types.addAll(extraction.types());
                relations.addAll(extraction.relations());
            }
        } catch (IOException | RuntimeException exception) {
            warnings.add("No se pudo parsear lote Java de " + sourceRoot.displayName()
                    + ": " + safeMessage(exception));
        }
        appendDiagnostics(diagnostics, warnings);
        return new ParsedCodeProject(sourceRoot.displayName(),
                List.of(ParsedCodeSourceRoot.from(sourceRoot)), List.copyOf(modules.values()),
                types, relations, warnings);
    }

    private static ParsedCodeProject empty(SourceRoot sourceRoot, List<String> warnings) {
        return new ParsedCodeProject(sourceRoot.displayName(),
                List.of(ParsedCodeSourceRoot.from(sourceRoot)), List.of(), List.of(), List.of(), warnings);
    }

    private static Map<Path, SourceFileCandidate> candidatesByPath(List<SourceFileCandidate> files) {
        Map<Path, SourceFileCandidate> candidates = new LinkedHashMap<>();
        for (SourceFileCandidate file : files) {
            candidates.put(file.absolutePath().toAbsolutePath().normalize(), file);
        }
        return candidates;
    }

    private static SourceFileCandidate candidateFor(CompilationUnitTree unit,
                                                     Map<Path, SourceFileCandidate> candidatesByPath,
                                                     List<SourceFileCandidate> fallbackFiles) {
        if (unit != null && unit.getSourceFile() != null) {
            try {
                URI uri = unit.getSourceFile().toUri();
                if (uri != null && "file".equalsIgnoreCase(uri.getScheme())) {
                    SourceFileCandidate candidate = candidatesByPath.get(Path.of(uri).toAbsolutePath().normalize());
                    if (candidate != null) {
                        return candidate;
                    }
                }
            } catch (RuntimeException ignored) {
                // Usa fallback por nombre cuando el JavaFileObject no expone una ruta normalizable.
            }
        }
        String sourceName = unit == null || unit.getSourceFile() == null ? "" : unit.getSourceFile().getName();
        return fallbackFiles.stream()
                .filter(file -> sourceName.endsWith(file.absolutePath().getFileName().toString()))
                .findFirst()
                .orElseGet(() -> fallbackFiles.getFirst());
    }

    private static String displayPath(SourceFileCandidate file, CompilationUnitTree unit) {
        if (file != null) {
            return file.relativePath().toString();
        }
        return unit == null || unit.getSourceFile() == null ? "archivo Java" : unit.getSourceFile().getName();
    }

    private static void appendDiagnostics(DiagnosticCollector<JavaFileObject> diagnostics, List<String> warnings) {
        int emitted = 0;
        for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
            if (diagnostic.getKind() == Diagnostic.Kind.ERROR && emitted < 25) {
                warnings.add("Java parser: " + sourceName(diagnostic) + ":" + diagnostic.getLineNumber()
                        + " - " + diagnostic.getMessage(Locale.ROOT));
                emitted++;
            }
        }
        long totalErrors = diagnostics.getDiagnostics().stream()
                .filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR)
                .count();
        if (totalErrors > emitted) {
            warnings.add("Java parser: se omitieron " + (totalErrors - emitted)
                    + " diagnósticos adicionales para mantener la vista previa legible.");
        }
    }

    private static String sourceName(Diagnostic<? extends JavaFileObject> diagnostic) {
        JavaFileObject source = diagnostic.getSource();
        return source == null ? "archivo Java" : source.getName();
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
    }
}
