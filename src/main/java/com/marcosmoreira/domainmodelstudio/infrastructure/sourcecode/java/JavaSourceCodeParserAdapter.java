package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.util.ArrayList;
import java.util.List;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/** Parser Java basado en javac/Tree API con selección real de JDK toolchain. */
public final class JavaSourceCodeParserAdapter implements SourceCodeParserPort {
    private final JavaToolchainParserBackendCapabilities capabilities;
    private final JavaExternalToolchainParser externalParser;

    public JavaSourceCodeParserAdapter() {
        this(new JavaExternalToolchainParser());
    }

    private JavaSourceCodeParserAdapter(JavaExternalToolchainParser externalParser) {
        this(new JavaToolchainParserBackendCapabilities(
                new com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.DefaultJavaToolchainLocator(),
                externalParser, ToolProvider.getSystemJavaCompiler(), Runtime.version().feature()), externalParser);
    }

    JavaSourceCodeParserAdapter(JavaToolchainParserBackendCapabilities capabilities,
                                JavaExternalToolchainParser externalParser) {
        this.capabilities = capabilities;
        this.externalParser = externalParser;
    }

    @Override
    public boolean supports(SourceLanguage language, SourceLanguageVersion version) {
        return capabilityFor(language, version).usableForRequestedMode();
    }

    @Override
    public SourceCodeParserBackendDescriptor backendDescriptor() {
        return capabilityFor(SourceLanguage.JAVA, SourceLanguageVersion.flexible(SourceLanguage.JAVA)).backend();
    }

    @Override
    public SourceCodeParserCapability capabilityFor(SourceLanguage language, SourceLanguageVersion version) {
        return capabilities.select(SourceCodeParserCapabilityRequest.withoutProjectContext(language, version)).capability();
    }

    @Override
    public SourceCodeParserCapability capabilityFor(SourceCodeParserCapabilityRequest request) {
        return capabilities.select(request).capability();
    }

    @Override
    public ParsedCodeProject parse(SourceCodeParseRequest request) {
        List<String> preWarnings = new ArrayList<>();
        SourceCodeParserCapabilityRequest capabilityRequest = SourceCodeParserCapabilityRequest.of(
                SourceLanguage.JAVA,
                request.languageVersion(),
                request.sourceRoot(),
                request.compatibilityProfile());
        JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection = capabilities.select(capabilityRequest);
        SourceCodeParserCapability capability = request.parserCapabilityOptional()
                .filter(selected -> selected.backend().language() == SourceLanguage.JAVA)
                .orElse(selection.capability());

        if (!capability.usableForRequestedMode()) {
            preWarnings.add("Java parser: la versión " + capability.requestedVersionLabel()
                    + " no puede analizarse con " + capability.backend().displayName() + ". "
                    + firstFinding(capability));
            return emptyProject(request, preWarnings);
        }

        List<SourceFileCandidate> javaFiles = request.files().stream()
                .filter(file -> file.language() == SourceLanguage.JAVA)
                .toList();
        if (javaFiles.isEmpty()) {
            return emptyProject(request, preWarnings);
        }

        // Reasocia la selección a la capability ya elegida por el registry cuando corresponda.
        if (!selection.capability().backend().id().equals(capability.backend().id())) {
            selection = capabilities.select(capabilityRequest);
        }

        if (selection.toolchain() == null) {
            preWarnings.add("Java parser: no existe una toolchain ejecutable para "
                    + capability.requestedVersionLabel() + ".");
            return emptyProject(request, preWarnings);
        }

        boolean previewEnabled = capabilities.previewEnabled(request.sourceRoot());
        if (capability.requiresAttention()) {
            preWarnings.add("Java parser: análisis degradado con " + capability.backend().displayName()
                    + " (" + capability.level() + "). " + firstFinding(capability));
        }
        ParsedCodeProject parsed;
        if (selection.externalWorker()) {
            try {
                parsed = externalParser.parse(selection.toolchain(), request, capability, previewEnabled);
            } catch (RuntimeException exception) {
                preWarnings.add("Java parser: falló el worker AST de " + selection.toolchain().displayLabel()
                        + ": " + safeMessage(exception));
                return emptyProject(request, preWarnings);
            }
        } else {
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                preWarnings.add("No se encontró el compilador Java del JDK que ejecuta DMS.");
                return emptyProject(request, preWarnings);
            }
            parsed = JavaJavacBatchParser.parse(request.sourceRoot(), javaFiles, compiler,
                    capabilities.javacOptions(capability, previewEnabled),
                    message -> request.progressListener().onProgress(message));
        }

        if (preWarnings.isEmpty()) {
            return parsed;
        }
        List<String> warnings = new ArrayList<>(preWarnings);
        warnings.addAll(parsed.warnings());
        return new ParsedCodeProject(parsed.projectName(), parsed.sourceRoots(), parsed.modules(), parsed.types(),
                parsed.relations(), warnings);
    }

    private static ParsedCodeProject emptyProject(SourceCodeParseRequest request, List<String> warnings) {
        return new ParsedCodeProject(request.sourceRoot().displayName(),
                List.of(ParsedCodeSourceRoot.from(request.sourceRoot())), List.of(), List.of(), List.of(), warnings);
    }

    private static String firstFinding(SourceCodeParserCapability capability) {
        return capability.findings().isEmpty() ? "Capacidad no disponible." : capability.findings().getFirst();
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
    }
}
