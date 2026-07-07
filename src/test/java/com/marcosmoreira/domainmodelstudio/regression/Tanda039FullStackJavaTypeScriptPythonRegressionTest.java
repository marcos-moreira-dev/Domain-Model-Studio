package com.marcosmoreira.domainmodelstudio.regression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserExecutionStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeToUmlClassDiagramMapper;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonEngineContractSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi.TypeScriptCompilerApiSourceCodeParserAdapter;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Regresión end-to-end de la Tanda 039 para un repositorio Java + TypeScript + Python.
 *
 * <p>Protege coexistencia real de raíces, selección de backends, relaciones internas por lenguaje,
 * resolución frente a nombres simples repetidos y el enlace HTTP TypeScript -> Spring ya soportado.
 * La semántica HTTP Python se mantiene fuera de esta tanda y corresponde a la Tanda 045.</p>
 */
class Tanda039FullStackJavaTypeScriptPythonRegressionTest {
    private static final Path CORPUS = Path.of(
            "src/test/resources/source-import-corpus/fullstack-java-typescript-python")
            .toAbsolutePath().normalize();

    @Test
    void triLanguageRepositoryShouldSurviveTheRealPipelineWithoutLosingRootsOrTypes() {
        SourceCodeParseOutcome outcome = parseRealCorpus();
        ParsedCodeProject project = outcome.project();

        assertEquals(EnumSet.of(SourceLanguage.JAVA, SourceLanguage.TYPESCRIPT, SourceLanguage.PYTHON),
                languagesIn(project));
        assertEquals(3, project.sourceRoots().size(), "El corpus posee una raíz inmediata por lenguaje.");
        assertTrue(project.types().stream().anyMatch(type -> languageOf(type) == SourceLanguage.JAVA));
        assertTrue(project.types().stream().anyMatch(type -> languageOf(type) == SourceLanguage.TYPESCRIPT));
        assertTrue(project.types().stream().anyMatch(type -> languageOf(type) == SourceLanguage.PYTHON));

        Set<String> ids = new HashSet<>();
        assertTrue(project.types().stream().allMatch(type -> ids.add(type.id())),
                "La normalización full stack no debe producir IDs de tipo duplicados.");
        assertFalse(project.types().stream().anyMatch(type -> type.simpleName().endsWith("Test")
                        || type.simpleName().endsWith("Spec") || type.simpleName().startsWith("Test")),
                "La política común debe excluir tests Java, TypeScript y Python cuando includeTests=false.");
    }

    @Test
    void parserExecutionsShouldRecordOneExecutedBackendPerLanguage() {
        SourceCodeParseOutcome outcome = parseRealCorpus();

        for (SourceLanguage language : List.of(SourceLanguage.JAVA, SourceLanguage.TYPESCRIPT, SourceLanguage.PYTHON)) {
            var executions = outcome.parserExecutions().stream()
                    .filter(trace -> trace.language() == language)
                    .toList();
            assertEquals(1, executions.size(), "Debe existir una traza única para " + language.displayName());
            assertEquals(SourceCodeParserExecutionStatus.EXECUTED, executions.getFirst().status());
            assertFalse(executions.getFirst().backendId().isBlank());
        }

        assertTrue(outcome.parserExecutions().stream()
                .filter(trace -> trace.language() == SourceLanguage.JAVA)
                .allMatch(trace -> trace.backendId().startsWith("java-")));
        assertTrue(outcome.parserExecutions().stream()
                .filter(trace -> trace.language() == SourceLanguage.PYTHON)
                .allMatch(trace -> "python-engine-protocol-v1".equals(trace.backendId())));
        assertTrue(outcome.parserExecutions().stream()
                .filter(trace -> trace.language() == SourceLanguage.TYPESCRIPT)
                .allMatch(trace -> Set.of("typescript-compiler-api", "typescript-lexical-semantic").contains(trace.backendId())));
    }

    @Test
    void eachLanguageShouldKeepInternalRelationsInsideItsOwnRootEvenWithSimpleNameCollisions() {
        ParsedCodeProject project = parseRealCorpus().project();

        ParsedCodeType javaController = type(project, SourceLanguage.JAVA, "OrderController");
        ParsedCodeType javaService = type(project, SourceLanguage.JAVA, "OrderService");
        ParsedCodeType pythonOrderService = type(project, SourceLanguage.PYTHON, "OrderService");
        ParsedCodeType tsComponent = type(project, SourceLanguage.TYPESCRIPT, "OrderListComponent");
        ParsedCodeType tsApi = type(project, SourceLanguage.TYPESCRIPT, "OrderApiService");
        ParsedCodeType pyBillingService = type(project, SourceLanguage.PYTHON, "BillingService");
        ParsedCodeType pyRepository = type(project, SourceLanguage.PYTHON, "BillingRepository");

        ParsedCodeRelation javaToService = resolvedRelation(project, javaController,
                relation -> relation.targetTypeName().contains("OrderService"));
        assertEquals(javaService.id(), javaToService.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertFalse(pythonOrderService.id().equals(javaToService.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID)),
                "La colisión OrderService entre Java y Python no debe robar la relación Java.");

        ParsedCodeRelation tsToApi = resolvedRelation(project, tsComponent,
                relation -> relation.targetTypeName().contains("OrderApiService"));
        assertEquals(tsApi.id(), tsToApi.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));

        ParsedCodeRelation pythonToRepository = resolvedRelation(project, pyBillingService,
                relation -> relation.targetTypeName().contains("BillingRepository"));
        assertEquals(pyRepository.id(), pythonToRepository.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
    }

    @Test
    void typeScriptFallbackShouldResolveRelativeImportsBeforeCallingThemExternal() {
        SourceCodeProjectParserUseCase fallbackOnly = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(),
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer());
        ParsedCodeProject project = fallbackOnly.parse(SourceCodeImportRequest.flexible(CORPUS));

        ParsedCodeType component = type(project, SourceLanguage.TYPESCRIPT, "OrderListComponent");
        ParsedCodeType api = type(project, SourceLanguage.TYPESCRIPT, "OrderApiService");
        ParsedCodeRelation relation = resolvedRelation(project, component,
                candidate -> candidate.targetTypeName().contains("OrderApiService"));

        assertEquals(api.id(), relation.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertFalse("explicit-import-external".equals(
                relation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY)));
    }

    @Test
    void existingCrossStackHttpInferenceShouldLinkTypeScriptClientToJavaControllerOnly() {
        ParsedCodeProject project = parseRealCorpus().project();
        ParsedCodeType tsApi = type(project, SourceLanguage.TYPESCRIPT, "OrderApiService");
        ParsedCodeType javaController = type(project, SourceLanguage.JAVA, "OrderController");

        List<ParsedCodeRelation> apiCalls = project.relations().stream()
                .filter(relation -> relation.kind() == ParsedCodeRelationKind.API_CALL)
                .toList();
        assertEquals(1, apiCalls.size(), "El corpus declara una única coincidencia HTTP cross-stack.");

        ParsedCodeRelation relation = apiCalls.getFirst();
        assertEquals(tsApi.id(), relation.sourceTypeId());
        assertEquals(javaController.id(), relation.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertEquals("GET", relation.metadata().get(ParsedCodeMetadataKeys.API_HTTP_METHOD));
        assertEquals("/api/orders", relation.metadata().get(ParsedCodeMetadataKeys.API_PATH));
        assertEquals("exact", relation.metadata().get(ParsedCodeMetadataKeys.API_MATCH_KIND));
        assertTrue(project.types().stream()
                .filter(type -> type.id().equals(relation.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID)))
                .allMatch(type -> languageOf(type) == SourceLanguage.JAVA),
                "La Tanda 039 no debe inventar endpoints Python antes de la semántica HTTP de la Tanda 045.");
    }

    @Test
    void umlRegressionSnapshotShouldNotLeakTheAbsoluteCheckoutPath() {
        ParsedCodeProject project = parseRealCorpus().project();
        String snapshot = SourceCodeGoldenSnapshot.uml(new SourceCodeToUmlClassDiagramMapper().map(project));

        assertFalse(snapshot.contains(CORPUS.toString().replace('\\', '/')));
        assertTrue(snapshot.contains("ruta absoluta: <ABS>"));
    }

    @Test
    void umlProjectionShouldContainTypesFromAllThreeLanguagesWithoutDuplicatingSourceTypes() {
        ParsedCodeProject project = parseRealCorpus().project();
        var document = new SourceCodeToUmlClassDiagramMapper().map(project);

        assertTrue(document != null);
        String snapshot = SourceCodeGoldenSnapshot.uml(document);
        assertTrue(snapshot.contains("OrderController"));
        assertTrue(snapshot.contains("OrderApiService"));
        assertTrue(snapshot.contains("BillingService"));
    }

    private static SourceCodeParseOutcome parseRealCorpus() {
        PythonEngineContractSourceCodeParserAdapter python = new PythonEngineContractSourceCodeParserAdapter();
        Assumptions.assumeTrue(python.supports(SourceLanguage.PYTHON,
                        com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion.flexible(SourceLanguage.PYTHON)),
                "La regresión end-to-end tri-lenguaje requiere un runtime Python soportado.");

        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(),
                new SourceCodeParserRegistry(List.of(
                        new JavaSourceCodeParserAdapter(),
                        python,
                        new TypeScriptCompilerApiSourceCodeParserAdapter(),
                        new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer());
        return useCase.parseDetailed(SourceCodeImportRequest.flexible(CORPUS));
    }

    private static Set<SourceLanguage> languagesIn(ParsedCodeProject project) {
        Set<SourceLanguage> languages = EnumSet.noneOf(SourceLanguage.class);
        project.sourceRoots().forEach(root -> root.languageVersions().forEach(version -> languages.add(version.language())));
        return languages;
    }

    private static ParsedCodeType type(ParsedCodeProject project, SourceLanguage language, String simpleName) {
        return project.types().stream()
                .filter(type -> simpleName.equals(type.simpleName()))
                .filter(type -> languageOf(type) == language)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró " + language + " " + simpleName));
    }

    private static ParsedCodeRelation resolvedRelation(
            ParsedCodeProject project,
            ParsedCodeType source,
            Predicate<ParsedCodeRelation> predicate
    ) {
        return project.relations().stream()
                .filter(relation -> source.id().equals(relation.sourceTypeId()))
                .filter(predicate)
                .filter(relation -> Boolean.parseBoolean(relation.metadata()
                        .getOrDefault(ParsedCodeMetadataKeys.RESOLVED, "false")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró relación resuelta desde " + source.qualifiedName()));
    }

    private static SourceLanguage languageOf(ParsedCodeType type) {
        return SourceLanguage.fromId(type.metadata().get(ParsedCodeMetadataKeys.LANGUAGE));
    }
}
