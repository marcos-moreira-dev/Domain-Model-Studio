package com.marcosmoreira.domainmodelstudio.bootstrap;

import com.marcosmoreira.domainmodelstudio.application.ApplicationServices;
import com.marcosmoreira.domainmodelstudio.application.services.*;
import com.marcosmoreira.domainmodelstudio.application.catalog.DefaultDiagramCategoryCatalog;
import com.marcosmoreira.domainmodelstudio.application.behavior.*;
import com.marcosmoreira.domainmodelstudio.application.architecture.*;
import com.marcosmoreira.domainmodelstudio.application.catalog.DefaultDiagramTypeRegistry;
import com.marcosmoreira.domainmodelstudio.application.catalog.DiagramCategoryCatalog;
import com.marcosmoreira.domainmodelstudio.application.catalog.DiagramTypeRegistry;
import com.marcosmoreira.domainmodelstudio.application.catalog.ListDiagramCategoriesUseCase;
import com.marcosmoreira.domainmodelstudio.application.catalog.ListDiagramTypesUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.DefaultCreateDataDictionaryUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.ValidateDataDictionaryUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.RemoveDataDictionaryItemUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.UpdateDataDictionaryFieldUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.UpdateDataDictionaryEntityUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.AddDataDictionaryFieldUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.AddDataDictionaryEntityUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.AddEntityUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.AddAttributeUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.AddRelationshipUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.DuplicateEntityUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.RemoveDiagramElementUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.AddBendPointUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.ChangeConnectorAnchorsUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.ChangeConnectorMarkerOrientationUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.ChangeDiagramAppearanceUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.ChangeElementStyleUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.MoveBendPointUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.MoveConnectorLabelUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.MoveElementUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.RemoveBendPointUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.RenameElementUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.UpdateNodeLayoutUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.UpdateRelationshipCardinalityUseCase;
import com.marcosmoreira.domainmodelstudio.application.editing.UpdateElementDescriptionUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportSvgUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportUmlClassVisualSnapshotSvgUseCase;
import com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized.UmlClassVisualSnapshotSvgExporter;
import com.marcosmoreira.domainmodelstudio.application.export.ExportMarkdownUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportPdfUseCase;
import com.marcosmoreira.domainmodelstudio.infrastructure.pdf.TheoryGuidePdfExporter;
import com.marcosmoreira.domainmodelstudio.application.importmodel.ImportMarkdownModelUseCase;
import com.marcosmoreira.domainmodelstudio.application.importbatch.MarkdownBatchImportUseCase;
import com.marcosmoreira.domainmodelstudio.application.layout.GenerateInitialChenLayoutUseCase;
import com.marcosmoreira.domainmodelstudio.application.layout.GenerateInitialCrowsFootLayoutUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.AddModuleMapDependencyUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.AddModuleMapModuleUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.CreateModuleMapUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.RemoveModuleMapItemUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.UpdateModuleMapDependencyUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.UpdateModuleMapModuleUseCase;
import com.marcosmoreira.domainmodelstudio.application.modulemap.ValidateModuleMapUseCase;
import com.marcosmoreira.domainmodelstudio.application.notation.SwitchNotationUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.PreviewSourceCodeImportUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogValidator;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.LoadSourceCompatibilityCatalogUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.UpdateSourceCompatibilityCatalogUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ResolveSemanticPluginUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ResolveSemanticTechnologySupportUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginCatalogAlignmentValidator;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRegistryValidator;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticSupportCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ReviewSemanticTechnologiesUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlClassUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlMemberUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlModuleUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlRelationUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.CreateUmlClassDiagramUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.GenerateUmlClassDiagramFromSourceCodeUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeToUmlClassDiagramMapper;
import com.marcosmoreira.domainmodelstudio.application.umlclass.RemoveUmlClassDiagramItemUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlClassUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlMemberUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlModuleUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlRelationUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.ValidateUmlClassDiagramUseCase;
import com.marcosmoreira.domainmodelstudio.application.rolespermissions.*;
import com.marcosmoreira.domainmodelstudio.application.screenflow.*;
import com.marcosmoreira.domainmodelstudio.application.wireframe.*;
import com.marcosmoreira.domainmodelstudio.application.project.OpenProjectUseCase;
import com.marcosmoreira.domainmodelstudio.application.project.SaveProjectUseCase;
import com.marcosmoreira.domainmodelstudio.application.validation.ValidateProjectUseCase;
import com.marcosmoreira.domainmodelstudio.application.workspace.DefaultCreateWorkspaceUseCase;
import com.marcosmoreira.domainmodelstudio.domain.validation.DiagramProjectValidator;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental.InMemorySourceCodeIncrementalParseCache;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental.Sha256SourceWorkspaceManifestFactory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.traceability.Sha256SourceCodeReproducibilityManifestFactory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.CompatibilityCatalogStoragePaths;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemCompatibilityCatalogRepository;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultSemanticPluginRegistryFactory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.EmbeddedSemanticSupportCatalogLoader;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.FileSystemSourceTechnologyInventory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonEngineContractSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi.TypeScriptCompilerApiSourceCodeParserAdapter;
import java.util.List;
import java.util.Objects;

/**
 * Factory de casos de uso de la capa application.
 *
 * <p>El bootstrap conoce la infraestructura concreta y compone las familias de
 * {@code ApplicationServices}. La capa de presentación recibe la fachada ya armada;
 * no debe instanciar repositorios, parsers ni servicios de infraestructura por su cuenta.</p>
 */

public final class ApplicationServicesFactory {

    private final InfrastructureServices infrastructureServices;

    public ApplicationServicesFactory(InfrastructureServices infrastructureServices) {
        this.infrastructureServices = Objects.requireNonNull(infrastructureServices, "infrastructureServices");
    }

    public ApplicationServices create() {
        DiagramProjectValidator validator = new DiagramProjectValidator();
        GenerateInitialChenLayoutUseCase chenLayoutUseCase = new GenerateInitialChenLayoutUseCase();
        GenerateInitialCrowsFootLayoutUseCase crowsFootLayoutUseCase = new GenerateInitialCrowsFootLayoutUseCase();
        DiagramCategoryCatalog categoryCatalog = new DefaultDiagramCategoryCatalog();
        DiagramTypeRegistry diagramTypeRegistry = new DefaultDiagramTypeRegistry();
        FileSystemSourceRootDetector sourceRootDetector = new FileSystemSourceRootDetector();
        FileSystemSourceDirectoryScanner sourceDirectoryScanner = new FileSystemSourceDirectoryScanner(sourceRootDetector);
        DetectSourceCompatibilityProfilesUseCase compatibilityDetector =
                new DetectSourceCompatibilityProfilesUseCase(
                        sourceRootDetector,
                        new FileSystemSourceCompatibilityProfileDetector());
        FileSystemCompatibilityCatalogRepository compatibilityCatalogRepository =
                new FileSystemCompatibilityCatalogRepository(CompatibilityCatalogStoragePaths.defaultDirectory());
        LoadSourceCompatibilityCatalogUseCase loadCompatibilityCatalogUseCase =
                new LoadSourceCompatibilityCatalogUseCase(compatibilityCatalogRepository);
        UpdateSourceCompatibilityCatalogUseCase updateCompatibilityCatalogUseCase =
                new UpdateSourceCompatibilityCatalogUseCase(
                        compatibilityCatalogRepository,
                        new CompatibilityCatalogValidator());
        SemanticSupportCatalog semanticSupportCatalog = new EmbeddedSemanticSupportCatalogLoader().load();
        SemanticPluginRegistry semanticPluginRegistry = new DefaultSemanticPluginRegistryFactory().create();
        validateSemanticPluginRegistry(semanticPluginRegistry, semanticSupportCatalog);
        ResolveSemanticTechnologySupportUseCase resolveSemanticTechnologySupportUseCase =
                new ResolveSemanticTechnologySupportUseCase(semanticSupportCatalog);
        ResolveSemanticPluginUseCase resolveSemanticPluginUseCase =
                new ResolveSemanticPluginUseCase(semanticPluginRegistry);
        ReviewSemanticTechnologiesUseCase reviewSemanticTechnologiesUseCase =
                new ReviewSemanticTechnologiesUseCase(
                        new FileSystemSourceTechnologyInventory(),
                        resolveSemanticTechnologySupportUseCase);
        SourceCodeProjectParserUseCase sourceCodeParserUseCase =
                createSourceCodeParserUseCase(sourceDirectoryScanner, compatibilityDetector);
        GenerateUmlClassDiagramFromSourceCodeUseCase sourceCodeUmlImportUseCase =
                createSourceCodeUmlImportUseCase(sourceCodeParserUseCase);
        PreviewSourceCodeImportUseCase sourceCodeImportPreviewUseCase =
                new PreviewSourceCodeImportUseCase(
                        sourceDirectoryScanner,
                        compatibilityDetector,
                        loadCompatibilityCatalogUseCase,
                        null,
                        reviewSemanticTechnologiesUseCase,
                        sourceCodeParserUseCase);
        ImportMarkdownModelUseCase importMarkdownModelUseCase = new ImportMarkdownModelUseCase(
                infrastructureServices.markdownModelParser(), validator);
        MarkdownBatchImportUseCase markdownBatchImportUseCase = new MarkdownBatchImportUseCase(
                infrastructureServices.markdownBatchCandidateReader(),
                importMarkdownModelUseCase,
                diagramTypeRegistry);

        return new ApplicationServices(
                new ProjectApplicationServices(
                        new SaveProjectUseCase(infrastructureServices.projectRepository()),
                        new OpenProjectUseCase(infrastructureServices.projectRepository(), validator),
                        infrastructureServices.sourceMarkdownSynchronizer(),
                        new ValidateProjectUseCase(validator)),
                new ImportApplicationServices(
                        importMarkdownModelUseCase,
                        markdownBatchImportUseCase,
                        sourceCodeUmlImportUseCase,
                        sourceCodeImportPreviewUseCase,
                        loadCompatibilityCatalogUseCase,
                        updateCompatibilityCatalogUseCase,
                        resolveSemanticTechnologySupportUseCase,
                        resolveSemanticPluginUseCase),
                new ExportApplicationServices(
                        new ExportSvgUseCase(infrastructureServices.svgDiagramExporter()),
                        new ExportUmlClassVisualSnapshotSvgUseCase(new UmlClassVisualSnapshotSvgExporter()),
                        new ExportMarkdownUseCase(infrastructureServices.markdownDiagramExporter()),
                        new ExportPdfUseCase(infrastructureServices.pdfDiagramExporter()),
                        infrastructureServices.exportDataDictionaryPdfUseCase(),
                        infrastructureServices.exportDataDictionaryMarkdownUseCase(),
                        infrastructureServices.exportOpenProjectsForClientUseCase(),
                        new TheoryGuidePdfExporter()),
                new CatalogApplicationServices(
                        new ListDiagramCategoriesUseCase(categoryCatalog),
                        new ListDiagramTypesUseCase(diagramTypeRegistry),
                        new DefaultCreateWorkspaceUseCase(diagramTypeRegistry)),
                new VisualApplicationServices(
                        chenLayoutUseCase,
                        crowsFootLayoutUseCase,
                        new SwitchNotationUseCase(chenLayoutUseCase, crowsFootLayoutUseCase),
                        new MoveElementUseCase(),
                        new AddBendPointUseCase(),
                        new MoveBendPointUseCase(),
                        new MoveConnectorLabelUseCase(),
                        new RemoveBendPointUseCase(),
                        new UpdateNodeLayoutUseCase(),
                        new ChangeElementStyleUseCase(),
                        new ChangeDiagramAppearanceUseCase(),
                        new ChangeConnectorAnchorsUseCase(),
                        new ChangeConnectorMarkerOrientationUseCase()),
                new DocumentationApplicationServices(infrastructureServices.exportAiResourcesUseCase()),
                new ConceptualModelApplicationServices(
                        new AddEntityUseCase(),
                        new AddAttributeUseCase(),
                        new AddRelationshipUseCase(),
                        new DuplicateEntityUseCase(),
                        new RemoveDiagramElementUseCase(),
                        new RenameElementUseCase(),
                        new UpdateElementDescriptionUseCase(),
                        new UpdateRelationshipCardinalityUseCase()),
                new DataDictionaryApplicationServices(
                        new DefaultCreateDataDictionaryUseCase(),
                        new AddDataDictionaryEntityUseCase(),
                        new AddDataDictionaryFieldUseCase(),
                        new UpdateDataDictionaryEntityUseCase(),
                        new UpdateDataDictionaryFieldUseCase(),
                        new RemoveDataDictionaryItemUseCase(),
                        new ValidateDataDictionaryUseCase()),
                new ModuleMapApplicationServices(
                        new CreateModuleMapUseCase(),
                        new AddModuleMapModuleUseCase(),
                        new AddModuleMapDependencyUseCase(),
                        new UpdateModuleMapModuleUseCase(),
                        new UpdateModuleMapDependencyUseCase(),
                        new RemoveModuleMapItemUseCase(),
                        new ValidateModuleMapUseCase()),
                new UmlClassApplicationServices(
                        new CreateUmlClassDiagramUseCase(),
                        new AddUmlModuleUseCase(),
                        new AddUmlClassUseCase(),
                        new AddUmlMemberUseCase(),
                        new AddUmlRelationUseCase(),
                        new UpdateUmlModuleUseCase(),
                        new UpdateUmlClassUseCase(),
                        new UpdateUmlMemberUseCase(),
                        new UpdateUmlRelationUseCase(),
                        new RemoveUmlClassDiagramItemUseCase(),
                        new ValidateUmlClassDiagramUseCase()),
                new RolesPermissionsApplicationServices(
                        new CreateRolesPermissionsUseCase(),
                        new AddRoleUseCase(),
                        new AddPermissionUseCase(),
                        new AddPermissionAssignmentUseCase(),
                        new UpdateRoleUseCase(),
                        new UpdatePermissionUseCase(),
                        new UpdatePermissionAssignmentUseCase(),
                        new RemoveRolesPermissionsItemUseCase(),
                        new ValidateRolesPermissionsUseCase()),
                new ScreenFlowApplicationServices(
                        new CreateScreenFlowUseCase(),
                        new AddScreenUseCase(),
                        new AddScreenTransitionUseCase(),
                        new UpdateScreenUseCase(),
                        new UpdateScreenTransitionUseCase(),
                        new RemoveScreenFlowItemUseCase(),
                        new ValidateScreenFlowUseCase()),
                new WireframeApplicationServices(
                        new CreateWireframeUseCase(),
                        new AddWireframeScreenUseCase(),
                        new AddWireframeComponentUseCase(),
                        new UpdateWireframeScreenUseCase(),
                        new UpdateWireframeComponentUseCase(),
                        new RemoveWireframeItemUseCase(),
                        new ValidateWireframeUseCase()),
                new BehaviorApplicationServices(
                        new CreateBehaviorDiagramUseCase(),
                        new AddBehaviorNodeUseCase(),
                        new AddBehaviorEdgeUseCase(),
                        new UpdateBehaviorNodeUseCase(),
                        new UpdateBehaviorEdgeUseCase(),
                        new RemoveBehaviorItemUseCase(),
                        new ValidateBehaviorDiagramUseCase()),
                new ArchitectureApplicationServices(
                        new CreateArchitectureDiagramUseCase(),
                        new AddArchitectureNodeUseCase(),
                        new AddArchitectureEdgeUseCase(),
                        new UpdateArchitectureNodeUseCase(),
                        new UpdateArchitectureEdgeUseCase(),
                        new RemoveArchitectureItemUseCase(),
                        new ValidateArchitectureDiagramUseCase())
        );
    }


    private void validateSemanticPluginRegistry(
            SemanticPluginRegistry registry,
            SemanticSupportCatalog catalog
    ) {
        java.util.ArrayList<String> problems = new java.util.ArrayList<>();
        problems.addAll(new SemanticPluginRegistryValidator().validate(registry));
        problems.addAll(new SemanticPluginCatalogAlignmentValidator().validate(registry, catalog));
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Registro de plugins semánticos inválido: " + String.join(" | ", problems));
        }
    }

    private SourceCodeProjectParserUseCase createSourceCodeParserUseCase(
            FileSystemSourceDirectoryScanner sourceDirectoryScanner,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector
    ) {
        SourceCodeParserRegistry parserRegistry = new SourceCodeParserRegistry(List.of(
                new JavaSourceCodeParserAdapter(),
                new PythonEngineContractSourceCodeParserAdapter(),
                new TypeScriptCompilerApiSourceCodeParserAdapter(),
                new TypeScriptSourceCodeParserAdapter()));
        return new SourceCodeProjectParserUseCase(
                sourceDirectoryScanner,
                parserRegistry,
                new ParsedCodeProjectNormalizer(),
                compatibilityDetector,
                new InMemorySourceCodeIncrementalParseCache(),
                new Sha256SourceCodeReproducibilityManifestFactory(),
                new Sha256SourceWorkspaceManifestFactory());
    }

    private GenerateUmlClassDiagramFromSourceCodeUseCase createSourceCodeUmlImportUseCase(
            SourceCodeProjectParserUseCase parserUseCase
    ) {
        return new GenerateUmlClassDiagramFromSourceCodeUseCase(
                parserUseCase,
                new SourceCodeToUmlClassDiagramMapper());
    }

}
