package com.marcosmoreira.domainmodelstudio.presentation.shell;
import com.marcosmoreira.domainmodelstudio.application.ApplicationServices;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCategory;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeDescriptor;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.wireframe.WireframeScreenTemplateKind;
import com.marcosmoreira.domainmodelstudio.domain.notation.NotationType;
import com.marcosmoreira.domainmodelstudio.presentation.canvas.DiagramCanvasViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.conceptual.ConceptualCanvasLegacyBridge;
import com.marcosmoreira.domainmodelstudio.presentation.datadictionary.DataDictionaryViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.modulemap.ModuleMapViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.freegraph.FreeGraphViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.logicalbusiness.LogicalBusinessViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.logicalbusinessgraph.LogicalBusinessGraphViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.umlclass.UmlClassDiagramViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.rolespermissions.RolesPermissionsViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.screenflow.ScreenFlowViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.wireframe.WireframeViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.behavior.BehaviorDiagramViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.architecture.ArchitectureDiagramViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.dialogs.ManualDialog;
import com.marcosmoreira.domainmodelstudio.presentation.inspector.InspectorViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.sidebar.ModelTreeViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.placeholder.PlaceholderWorkspaceViewModel;
import com.marcosmoreira.domainmodelstudio.presentation.shell.commands.*;
import com.marcosmoreira.domainmodelstudio.presentation.sidedock.SideDockModuleId;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ActiveOutputResolver;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ExportFormat;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ProjectExportFormatPolicy;
import java.nio.file.Path;
import java.util.*;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.application.Platform;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import javafx.scene.control.*;
/**
 * Manejador de comandos globales del shell.
 *
 * <p>Esta clase permanece en presentation porque conoce interacciones de escritorio como
 * FileChooser. La lógica real se delega a application; la actualización visual se limita
 * a ViewModels pequeños.</p>
 */
public final class MainShellCommandHandler {
    private final MainShellState shellState;
    private final ApplicationServices applicationServices;
    private final ModelTreeViewModel modelTreeViewModel;
    private final DiagramCanvasViewModel canvasViewModel;
    private final InspectorViewModel inspectorViewModel;
    private final DataDictionaryViewModel dataDictionaryViewModel;
    private final ModuleMapViewModel moduleMapViewModel;
    private final UmlClassDiagramViewModel umlClassDiagramViewModel;
    private final RolesPermissionsViewModel rolesPermissionsViewModel;
    private final ScreenFlowViewModel screenFlowViewModel;
    private final WireframeViewModel wireframeViewModel;
    private final BehaviorDiagramViewModel behaviorDiagramViewModel;
    private final ArchitectureDiagramViewModel architectureDiagramViewModel;
    private final FreeGraphViewModel freeGraphViewModel;
    private final LogicalBusinessViewModel logicalBusinessViewModel;
    private final LogicalBusinessGraphViewModel logicalBusinessGraphViewModel;
    private final ProjectSessionCoordinator projectSessionCoordinator = new ProjectSessionCoordinator();
    private final ProjectHistoryCoordinator projectHistoryCoordinator;
    private final ImportCommandHandler importCommandHandler;
    private final DiagramCommandHandler diagramCommandHandler;
    private final ExportCommandHandler exportCommandHandler;
    private final ViewCommandHandler viewCommandHandler;
    private final ConceptualModelShellCommands conceptualModelCommands;
    private final DataDictionaryShellCommands dataDictionaryCommands;
    private final ModuleMapShellCommands moduleMapCommands;
    private final UmlClassShellCommands umlClassCommands;
    private final SourceRepositoryRefreshShellCommand sourceRepositoryRefreshCommand;
    private final AdministrativeWorkspaceShellCommands administrativeWorkspaceCommands;
    private final BehaviorDiagramShellCommands behaviorDiagramCommands;
    private final ArchitectureDiagramShellCommands architectureDiagramCommands;
    private final FreeGraphShellCommands freeGraphCommands;
    private final ActiveOutputResolver activeOutputResolver;
    private final SpecializedWorkspaceCoordinator specializedWorkspaces;
    private final ClientBatchExportCoordinator clientBatchExportCoordinator;
    private final NewProjectFactory newProjectFactory;
    private final ValidationDialogPresenter validationDialogPresenter;
    private final ProjectValidationCoordinator projectValidationCoordinator;
    private final EditorActivationGuard editorActivationGuard;
    private final SpecializedProjectSynchronizer specializedProjectSynchronizer;
    private final ProjectSaveCoordinator projectSaveCoordinator;
    private final ProjectCreationCoordinator projectCreationCoordinator;
    private final ProjectOpenCoordinator projectOpenCoordinator;
    private final UnsavedChangesDialog unsavedChangesDialog;
    private final VisualLayerOrderShellCommands visualLayerOrderCommands;
    private final VisualNodeSizeShellCommands visualNodeSizeCommands;
    private final VisualSelectionTransferCoordinator visualSelectionTransferCoordinator;
    private final GraphAutoLayoutCoordinator graphAutoLayoutCoordinator;
    public MainShellCommandHandler(
            MainShellState shellState,
            ApplicationServices applicationServices,
            ModelTreeViewModel modelTreeViewModel,
            DiagramCanvasViewModel canvasViewModel,
            InspectorViewModel inspectorViewModel,
            DataDictionaryViewModel dataDictionaryViewModel,
            ModuleMapViewModel moduleMapViewModel,
            UmlClassDiagramViewModel umlClassDiagramViewModel,
            RolesPermissionsViewModel rolesPermissionsViewModel,
            ScreenFlowViewModel screenFlowViewModel,
            WireframeViewModel wireframeViewModel,
            BehaviorDiagramViewModel behaviorDiagramViewModel,
            ArchitectureDiagramViewModel architectureDiagramViewModel,
            FreeGraphViewModel freeGraphViewModel,
            LogicalBusinessViewModel logicalBusinessViewModel,
            LogicalBusinessGraphViewModel logicalBusinessGraphViewModel
    ) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
        this.graphAutoLayoutCoordinator = new GraphAutoLayoutCoordinator(shellState);
        this.applicationServices = Objects.requireNonNull(applicationServices, "applicationServices");
        this.modelTreeViewModel = Objects.requireNonNull(modelTreeViewModel, "modelTreeViewModel");
        this.canvasViewModel = Objects.requireNonNull(canvasViewModel, "canvasViewModel");
        this.inspectorViewModel = Objects.requireNonNull(inspectorViewModel, "inspectorViewModel");
        this.dataDictionaryViewModel = Objects.requireNonNull(dataDictionaryViewModel, "dataDictionaryViewModel");
        this.moduleMapViewModel = Objects.requireNonNull(moduleMapViewModel, "moduleMapViewModel");
        this.umlClassDiagramViewModel = Objects.requireNonNull(umlClassDiagramViewModel, "umlClassDiagramViewModel");
        this.rolesPermissionsViewModel = Objects.requireNonNull(rolesPermissionsViewModel, "rolesPermissionsViewModel");
        this.screenFlowViewModel = Objects.requireNonNull(screenFlowViewModel, "screenFlowViewModel");
        this.wireframeViewModel = Objects.requireNonNull(wireframeViewModel, "wireframeViewModel");
        this.behaviorDiagramViewModel = Objects.requireNonNull(behaviorDiagramViewModel, "behaviorDiagramViewModel");
        this.architectureDiagramViewModel = Objects.requireNonNull(architectureDiagramViewModel, "architectureDiagramViewModel");
        this.freeGraphViewModel = Objects.requireNonNull(freeGraphViewModel, "freeGraphViewModel");
        this.logicalBusinessViewModel = Objects.requireNonNull(logicalBusinessViewModel, "logicalBusinessViewModel");
        this.logicalBusinessGraphViewModel = Objects.requireNonNull(logicalBusinessGraphViewModel, "logicalBusinessGraphViewModel");
        this.activeOutputResolver = new ActiveOutputResolver(
                this.canvasViewModel,
                this.dataDictionaryViewModel,
                this.moduleMapViewModel,
                this.umlClassDiagramViewModel,
                this.rolesPermissionsViewModel,
                this.screenFlowViewModel,
                this.wireframeViewModel,
                this.behaviorDiagramViewModel,
                this.architectureDiagramViewModel,
                this.freeGraphViewModel,
                this.logicalBusinessViewModel,
                this.logicalBusinessGraphViewModel,
                this::activeProjectForOutput);
        this.specializedWorkspaces = new SpecializedWorkspaceCoordinator(
                new ConceptualCanvasLegacyBridge(this.modelTreeViewModel, this.canvasViewModel, this.inspectorViewModel),
                this.dataDictionaryViewModel,
                this.moduleMapViewModel,
                this.umlClassDiagramViewModel,
                this.rolesPermissionsViewModel,
                this.screenFlowViewModel,
                this.wireframeViewModel,
                this.behaviorDiagramViewModel,
                this.architectureDiagramViewModel,
                this.freeGraphViewModel,
                this.logicalBusinessViewModel,
                this.logicalBusinessGraphViewModel);
        this.visualLayerOrderCommands = new VisualLayerOrderShellCommands(
                this.shellState, this.specializedWorkspaces, this::activeProjectForOutput);
        this.visualNodeSizeCommands = new VisualNodeSizeShellCommands(
                this.shellState, this.specializedWorkspaces, this::activeProjectForOutput);
        ShellCommandContext commandContext = new ShellCommandContext(
                this.shellState,
                this.applicationServices,
                this.modelTreeViewModel,
                this.canvasViewModel,
                this.inspectorViewModel,
                this.activeOutputResolver);
        this.importCommandHandler = new ImportCommandHandler(commandContext, new ShellProjectTabOpener(
                this::openProjectInNewTab, this::openSourceProjectInNewTab, this.projectSessionCoordinator, this.shellState, this::activateProjectSession));
        this.diagramCommandHandler = new DiagramCommandHandler(commandContext, this::markCurrentSessionDirty);
        this.exportCommandHandler = new ExportCommandHandler(commandContext);
        this.viewCommandHandler = new ViewCommandHandler(commandContext);
        this.conceptualModelCommands = new ConceptualModelShellCommands(commandContext, this::markCurrentSessionDirty);
        this.clientBatchExportCoordinator = new ClientBatchExportCoordinator(
                this.shellState,
                this.applicationServices,
                new ProjectExportFormatPolicy(),
                this.activeOutputResolver,
                this.projectSessionCoordinator.sessionsByTabId(),
                this::currentProjectForSaving,
                this::activateProjectSession,
                this::activateHomeTab,
                this.projectSessionCoordinator::activeProjectTabId);
        this.newProjectFactory = new NewProjectFactory(this.applicationServices);
        ProjectCreationCoordinator.ProjectOpenTarget projectOpenTarget = new ShellProjectOpenTarget(
                this::openProjectInNewTab, this::openPlaceholderInNewTab);
        this.projectCreationCoordinator = new ProjectCreationCoordinator(
                this.shellState,
                this.applicationServices,
                this.projectSessionCoordinator,
                this.newProjectFactory,
                projectOpenTarget);
        this.projectOpenCoordinator = new ProjectOpenCoordinator(
                this.shellState,
                this.applicationServices,
                projectOpenTarget,
                this.canvasViewModel::replaceRecentProjects);
        this.editorActivationGuard = new EditorActivationGuard(this.shellState);
        this.specializedProjectSynchronizer = new SpecializedProjectSynchronizer(this.shellState, this::activeSession);
        this.sourceRepositoryRefreshCommand = new SourceRepositoryRefreshShellCommand(
                this.shellState,
                this::activeSession,
                this.specializedWorkspaces::replaceActiveProjectIfCompatible,
                this.applicationServices.importServices().generateUmlClassDiagramFromSourceCodeUseCase());
        this.projectHistoryCoordinator = new ProjectHistoryCoordinator(
                this.shellState,
                this.projectSessionCoordinator,
                this::activeSession,
                this::currentProjectForSaving,
                this.specializedWorkspaces::replaceActiveProjectIfCompatible,
                this::showProjectInEditor,
                this::refreshSessionDirtyState,
                this::refreshActiveOutputState);
        this.projectSaveCoordinator = new ProjectSaveCoordinator(
                this.shellState,
                this.applicationServices,
                this::activeSession,
                this::currentProjectForSaving,
                this::markCurrentSessionSaved,
                this.canvasViewModel::replaceRecentProjects);
        this.unsavedChangesDialog = new UnsavedChangesDialog(
                this.shellState,
                this::saveCurrentProject,
                () -> saveAllDirtyProjects(true));
        this.validationDialogPresenter = new ValidationDialogPresenter();
        this.visualSelectionTransferCoordinator = new VisualSelectionTransferCoordinator(
                this.shellState,
                this.projectSessionCoordinator,
                this.freeGraphViewModel,
                this.logicalBusinessGraphViewModel,
                this::activateProjectSession,
                this::refreshActiveOutputState);
        this.projectValidationCoordinator = new ProjectValidationCoordinator(
                this.shellState,
                this.dataDictionaryViewModel,
                this.moduleMapViewModel,
                this.umlClassDiagramViewModel,
                this.rolesPermissionsViewModel,
                this.screenFlowViewModel,
                this.wireframeViewModel,
                this.behaviorDiagramViewModel,
                this.architectureDiagramViewModel,
                this.freeGraphViewModel,
                this.logicalBusinessViewModel,
                this.logicalBusinessGraphViewModel,
                this.validationDialogPresenter);
        this.dataDictionaryCommands = new DataDictionaryShellCommands(
                this.shellState,
                this.dataDictionaryViewModel,
                this.projectValidationCoordinator,
                this.exportCommandHandler);
        this.moduleMapCommands = new ModuleMapShellCommands(
                this.shellState,
                this.moduleMapViewModel,
                this.projectValidationCoordinator);
        this.umlClassCommands = new UmlClassShellCommands(
                this.shellState,
                this.umlClassDiagramViewModel,
                this.projectValidationCoordinator,
                this.specializedProjectSynchronizer);
        this.administrativeWorkspaceCommands = new AdministrativeWorkspaceShellCommands(
                this.rolesPermissionsViewModel,
                this.screenFlowViewModel,
                this.wireframeViewModel,
                this.projectValidationCoordinator,
                this.specializedProjectSynchronizer,
                this.editorActivationGuard);
        this.behaviorDiagramCommands = new BehaviorDiagramShellCommands(
                this.shellState,
                this.behaviorDiagramViewModel,
                this.projectValidationCoordinator,
                this.specializedProjectSynchronizer);
        this.architectureDiagramCommands = new ArchitectureDiagramShellCommands(
                this.shellState,
                this.architectureDiagramViewModel,
                this.projectValidationCoordinator,
                this.specializedProjectSynchronizer);
        this.freeGraphCommands = new FreeGraphShellCommands(
                this.freeGraphViewModel,
                this.projectValidationCoordinator,
                this.specializedProjectSynchronizer,
                this.editorActivationGuard,
                this.graphAutoLayoutCoordinator);
        this.canvasViewModel.replaceRecentProjects(this.projectOpenCoordinator.recentProjects()); this.canvasViewModel.registerRecentProjectOpenAction(this.projectOpenCoordinator::requestOpenRecentProject);
        installProjectSessionSync();
    }
    private void installProjectSessionSync() {
        canvasViewModel.currentProjectProperty().addListener((observable, previous, current) -> {
            if (projectSessionCoordinator.activatingProjectSession() || projectSessionCoordinator.activeProjectTabId() == null || current == null) {
                return;
            }
            ProjectSession session = projectSessionCoordinator.activeSession();
            if (session != null && !session.isPlaceholder()) {
                session.rememberEditTransition(previous, current);
                session.project = current;
                shellState.updateProjectTab(session.tabId, current.metadata().title(), session.dirty);
            }
        });
    }
    public void activateEditorTab(String tabId) {
        if (tabId == null || tabId.isBlank() || MainShellState.HOME_TAB_ID.equals(tabId)) {
            activateHomeTab();
            return;
        }
        ProjectSession session = projectSessionCoordinator.get(tabId);
        if (session == null) {
            shellState.updateStatus("La pestaña ya no está disponible.");
            activateHomeTab();
            return;
        }
        activateProjectSession(session, "Proyecto abierto");
    }
    public void closeEditorTab(String tabId) {
        if (tabId == null || MainShellState.HOME_TAB_ID.equals(tabId)) {
            activateHomeTab();
            return;
        }
        ProjectSession session = projectSessionCoordinator.get(tabId);
        if (session == null) {
            return;
        }
        if (!confirmBeforeClosingSession(session)) {
            shellState.updateStatus("Cierre de pestaña cancelado.");
            return;
        }
        boolean wasActive = tabId.equals(projectSessionCoordinator.activeProjectTabId());
        Optional<String> nextVisibleTabId = wasActive ? shellState.adjacentProjectTabIdAfterClosing(tabId) : Optional.empty();
        projectSessionCoordinator.remove(tabId);
        shellState.removeProjectTab(tabId);
        if (wasActive) {
            ProjectSession next = nextVisibleTabId.map(projectSessionCoordinator::get).orElse(null);
            if (next == null) {
                activateHomeTab();
            } else {
                activateProjectSession(next, "Proyecto abierto");
            }
        } else {
            shellState.updateStatus("Pestaña cerrada.");
        }
    }
    public void reorderEditorTabAfter(String movedTabId, String targetTabId) {
        boolean reordered = shellState.moveProjectTabAfter(movedTabId, targetTabId);
        if (reordered) {
            shellState.updateStatus("Pestañas reordenadas.");
        }
    }
    private void activateHomeTab() {
        projectSessionCoordinator.activateHome();
        projectSessionCoordinator.runActivating(() -> {
            clearAllProjectViews();
            shellState.showNoProjectState();
            refreshActiveOutputState();
            shellState.setActiveEditorTab(MainShellState.HOME_TAB_ID);
        });
    }
    private void openProjectInNewTab(DiagramProject project, String statusLabel, boolean dirty) {
        openProjectInNewTab(project, statusLabel, dirty, null);
    }
    private void openProjectInNewTab(DiagramProject project, String statusLabel, boolean dirty, Path projectFile) {
        ProjectSession session = projectSessionCoordinator.createProjectSession(project, dirty, projectFile);
        shellState.addProjectTab(session.tabId, project.metadata().title(), dirty, project.metadata().diagramTypeId());
        activateProjectSession(session, statusLabel);
    }

    private void openSourceProjectInNewTab(
            DiagramProject project,
            String statusLabel,
            boolean dirty,
            SourceRepositorySession sourceRepositorySession
    ) {
        ProjectSession session = projectSessionCoordinator.createSourceProjectSession(
                project, dirty, null, sourceRepositorySession);
        shellState.addProjectTab(session.tabId, project.metadata().title(), dirty, project.metadata().diagramTypeId());
        activateProjectSession(session, statusLabel);
    }
    private void activateProjectSession(ProjectSession session, String statusLabel) {
        projectSessionCoordinator.activate(session);
        projectSessionCoordinator.runActivating(() -> {
            if (session.isPlaceholder()) {
                clearAllProjectViews();
                shellState.showPlaceholderState(session.placeholder, statusLabel);
                refreshSessionDirtyState(session);
                refreshActiveOutputState();
                return;
            }
            showProjectInEditor(session.project, statusLabel);
            refreshSessionDirtyState(session);
            refreshActiveOutputState();
        });
    }
    private void showProjectInEditor(DiagramProject project, String statusLabel) {
        clearAllProjectViews();
        if (!specializedWorkspaces.loadIfSpecialized(project)) {
            shellState.updateStatus("No hay workspace registrado para "
                    + project.metadata().diagramTypeId().value() + ".");
        }
        shellState.showProjectState(project, statusLabel);
    }
    private void clearAllProjectViews() {
        clearSpecializedEditors();
    }
    private void clearSpecializedEditors() {
        specializedWorkspaces.clearAll();
    }
    private void refreshSessionDirtyState(ProjectSession session) {
        if (session.dirty) {
            shellState.markDirty();
        } else {
            shellState.markSaved();
        }
        shellState.setActiveEditorTab(session.tabId);
        shellState.updateProjectTab(session.tabId, session.title(), session.dirty);
    }
    private ProjectSession activeSession() {
        return projectSessionCoordinator.activeSession();
    }
    private Optional<DiagramProject> activeProjectForOutput() {
        ProjectSession session = activeSession();
        if (session == null || session.isPlaceholder()) {
            return Optional.empty();
        }
        Optional<DiagramProject> editorProject = currentProjectFromActiveEditor()
                .filter(project -> sameSessionProject(session, project));
        return editorProject.or(() -> Optional.ofNullable(session.project));
    }
    private void refreshActiveOutputState() {
        Set<ExportFormat> formats = activeOutputResolver.activeOutput()
                .map(output -> output.descriptor().supportedFormats())
                .orElse(Set.of());
        shellState.setActiveExportFormats(formats);
    }
    private void markCurrentSessionDirty() {
        ProjectSession session = activeSession();
        if (session != null) {
            refreshSessionProjectFromActiveEditor(session);
            session.dirty = true;
            shellState.updateProjectTab(session.tabId, session.title(), true);
        }
        shellState.markDirty();
    }
    private void markCurrentSessionSaved() {
        ProjectSession session = activeSession();
        if (session != null) {
            refreshSessionProjectFromActiveEditor(session);
            session.dirty = false;
            shellState.updateProjectTab(session.tabId, session.title(), false);
        }
        shellState.markSaved();
    }
    private void refreshSessionProjectFromActiveEditor(ProjectSession session) {
        if (session == null || session.isPlaceholder()) {
            return;
        }
        currentProjectFromActiveEditor()
                .filter(project -> sameSessionProject(session, project))
                .ifPresent(project -> session.project = project);
    }
    private boolean sameSessionProject(ProjectSession session, DiagramProject project) {
        if (session == null || project == null || session.project == null) {
            return false;
        }
        return Objects.equals(session.project.metadata().id(), project.metadata().id())
                && Objects.equals(session.project.metadata().diagramTypeId(), project.metadata().diagramTypeId());
    }
    private Optional<DiagramProject> currentProjectFromActiveEditor() {
        DiagramProject current = canvasViewModel.currentProject();
        if (current != null) {
            return Optional.of(current);
        }
        return firstActiveSpecializedProject();
    }
    private Optional<DiagramProject> firstActiveSpecializedProject() {
        return specializedWorkspaces.firstActiveProject();
    }
    private boolean confirmBeforeClosingSession(ProjectSession session) {
        if (!session.dirty) {
            return true;
        }
        if (session.tabId.equals(projectSessionCoordinator.activeProjectTabId())) {
            return confirmBeforeReplacingProject("cerrar esta pestaña");
        }
        ButtonType discard = new ButtonType("Cerrar sin guardar", ButtonBar.ButtonData.NO);
        ButtonType cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Cambios sin guardar");
        alert.setHeaderText("La pestaña tiene cambios sin guardar.");
        alert.setContentText("Activa la pestaña para guardarla o ciérrala sin guardar.");
        alert.getButtonTypes().setAll(discard, cancel);
        return alert.showAndWait().orElse(cancel) == discard;
    }
    public BooleanProperty projectOpenProperty() {
        return shellState.projectOpenProperty();
    }
    public BooleanProperty saveableProjectOpenProperty() {
        return shellState.saveableProjectOpenProperty();
    }
    public ObjectProperty<NotationType> activeNotationProperty() {
        return shellState.activeNotationProperty();
    }
    public void requestNewProject() { projectCreationCoordinator.requestNewProject(); }
    private void openPlaceholderInNewTab(
            DiagramProject project,
            DiagramTypeDescriptor descriptor,
            boolean dirty,
            String statusLabel,
            Path projectFile
    ) {
        PlaceholderWorkspaceViewModel placeholder = PlaceholderWorkspaceViewModel.from(
                descriptor,
                categoryDisplayName(descriptor));
        ProjectSession session = projectSessionCoordinator.createPlaceholderSession(project, placeholder, dirty, projectFile);
        shellState.addProjectTab(session.tabId, placeholder.title(), dirty, descriptor.id());
        activateProjectSession(session, statusLabel);
    }
    private String categoryDisplayName(DiagramTypeDescriptor descriptor) {
        return applicationServices.listDiagramCategoriesUseCase().execute().stream()
                .filter(category -> category.id().equals(descriptor.categoryId()))
                .map(DiagramCategory::displayName)
                .findFirst()
                .orElse(descriptor.categoryId().value());
    }
    public void requestOpenProject() { projectOpenCoordinator.requestOpenProject(); }
    private BulkCloseDecision confirmBeforeClosingAllSessions() {
        boolean anyDirty = projectSessionCoordinator.sessions().stream().anyMatch(session -> session.dirty);
        if (!anyDirty) return BulkCloseDecision.DISCARD_AND_CLOSE;
        long dirtyCount = projectSessionCoordinator.sessions().stream().filter(session -> session.dirty).count();
        ButtonType saveAll = new ButtonType("Guardar todos y cerrar", ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType("Cerrar todos sin guardar", ButtonBar.ButtonData.NO);
        ButtonType cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Cambios sin guardar");
        alert.setHeaderText("Hay " + dirtyCount + " pestaña(s) con cambios sin guardar.");
        alert.setContentText("Puedes guardar todos los proyectos con cambios, cerrar descartando los cambios pendientes o cancelar la operación.");
        alert.getButtonTypes().setAll(saveAll, discard, cancel);
        ButtonType selected = alert.showAndWait().orElse(cancel);
        if (selected == saveAll) return BulkCloseDecision.SAVE_ALL_AND_CLOSE;
        if (selected == discard) return BulkCloseDecision.DISCARD_AND_CLOSE;
        return BulkCloseDecision.CANCEL;
    }
    private boolean saveAllDirtyProjects(boolean keepLastActivatedSession) {
        if (projectSessionCoordinator.sessions().isEmpty()) { shellState.updateStatus("No hay proyectos abiertos para guardar."); return true; }
        refreshSessionProjectFromActiveEditor(activeSession());
        List<ProjectSession> dirtyProjectSessions = projectSessionCoordinator.sessions().stream()
                .filter(session -> session.dirty).filter(session -> !session.isPlaceholder())
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        long dirtyPlaceholders = projectSessionCoordinator.sessions().stream()
                .filter(session -> session.dirty).filter(ProjectSession::isPlaceholder).count();
        if (dirtyPlaceholders > 0) {
            shellState.updateStatus("Guardar todos no puede continuar: hay vistas de planificación con cambios no guardables.");
            return false;
        }
        if (dirtyProjectSessions.isEmpty()) { shellState.updateStatus("No hay cambios pendientes para guardar."); return true; }
        String originalTabId = projectSessionCoordinator.activeProjectTabId();
        int savedCount = 0;
        for (ProjectSession session : dirtyProjectSessions) {
            activateProjectSession(session, "Guardando proyecto");
            if (!saveCurrentProject()) {
                restoreActiveSessionAfterBulkSave(originalTabId);
                shellState.updateStatus("Guardar todos cancelado o incompleto en: " + session.title());
                return false;
            }
            savedCount++;
        }
        if (!keepLastActivatedSession) restoreActiveSessionAfterBulkSave(originalTabId);
        shellState.updateStatus("Guardar todos completado: " + savedCount + " proyecto(s) guardado(s).");
        return true;
    }
    private void restoreActiveSessionAfterBulkSave(String originalTabId) {
        if (originalTabId == null) { activateHomeTab(); return; }
        ProjectSession original = projectSessionCoordinator.get(originalTabId);
        if (original != null) activateProjectSession(original, "Proyecto abierto"); else activateHomeTab();
    }
    public void requestUndo() { projectHistoryCoordinator.requestUndo(); }
    public void requestRedo() { projectHistoryCoordinator.requestRedo(); }
    public void requestSaveProject() { saveCurrentProject(); }
    public void requestSaveProjectAs() { saveCurrentProjectWithDialog(true); }
    public void requestSaveAllProjects() { saveAllDirtyProjects(false); }
    public void requestCloseProject() {
        if (projectSessionCoordinator.activeProjectTabId() == null) {
            shellState.updateStatus("No hay proyecto abierto para cerrar.");
            return;
        }
        closeEditorTab(projectSessionCoordinator.activeProjectTabId());
    }
    public void requestCloseAllProjects() {
        if (projectSessionCoordinator.sessions().isEmpty()) {
            shellState.updateStatus("No hay proyectos abiertos para cerrar.");
            return;
        }
        refreshSessionProjectFromActiveEditor(activeSession());
        BulkCloseDecision decision = confirmBeforeClosingAllSessions();
        if (decision == BulkCloseDecision.CANCEL) {
            shellState.updateStatus("Cierre de todos los proyectos cancelado.");
            return;
        }
        if (decision == BulkCloseDecision.SAVE_ALL_AND_CLOSE && !saveAllDirtyProjects(true)) {
            shellState.updateStatus("Cierre de todos los proyectos cancelado porque no se pudo completar Guardar todos.");
            return;
        }
        closeAllProjectSessionsWithoutPrompt();
        shellState.updateStatus("Todos los proyectos abiertos fueron cerrados.");
    }
    private void closeAllProjectSessionsWithoutPrompt() { projectSessionCoordinator.clearProjectSessions(); shellState.removeAllProjectTabs(); activateHomeTab(); }
    public void requestExitApplication() {
        if (canCloseApplication()) {
            Platform.exit();
        } else {
            shellState.updateStatus("Salida cancelada.");
        }
    }
    public boolean canCloseApplication() {
        refreshSessionProjectFromActiveEditor(activeSession());
        return unsavedChangesDialog.confirmBeforeApplicationExit(projectSessionCoordinator.sessions());
    }
    public ObjectProperty<DiagramTypeId> activeDiagramTypeProperty() {
        return shellState.activeDiagramTypeProperty();
    }
    public ObjectProperty<Set<ExportFormat>> activeExportFormatsProperty() {
        return shellState.activeExportFormatsProperty();
    }
    public void requestOpenManual() {
        ManualDialog.show(applicationServices.exportServices().exportTheoryGuidePdfUseCase());
        shellState.updateStatus("Guía académica abierta.");
    }
    public void requestExportAiResources() {
        importCommandHandler.requestExportAiResources();
    }
    public void requestOpenExampleProject() {
        importCommandHandler.requestOpenExampleProject();
    }
    public void requestImportMarkdown() {
        importCommandHandler.requestImportMarkdown();
    }
    public void requestImportMarkdownFolder() {
        importCommandHandler.requestImportMarkdownFolder();
    }
    public void requestImportUmlClassFromSourceCode() { importCommandHandler.requestImportUmlClassFromSourceCode(); }
    public void requestRefreshUmlClassFromSourceCode() { sourceRepositoryRefreshCommand.execute(); }
    public boolean importMarkdownFile(Path markdownFile) {
        return importCommandHandler.importMarkdownFile(markdownFile);
    }
    public void synchronizeStructuralEditFromCanvas(DiagramProject project) {
        conceptualModelCommands.synchronizeStructuralEditFromCanvas(project);
    }
    public void synchronizeDataDictionaryEdit(DiagramProject project) {
        specializedProjectSynchronizer.synchronize(project, "Diccionario de datos actualizado");
    }
    public void synchronizeModuleMapEdit(DiagramProject project) {
        specializedProjectSynchronizer.synchronize(project, "Mapa de módulos actualizado");
    }
    public void synchronizeLogicalBusinessEdit(DiagramProject project) {
        if (projectSessionCoordinator.activatingProjectSession() || project == null) {
            return;
        }
        specializedProjectSynchronizer.synchronize(project, "Levantamiento lógico actualizado");
        refreshActiveOutputState();
    }
    public void synchronizeLogicalBusinessGraphEdit(DiagramProject project) {
        if (projectSessionCoordinator.activatingProjectSession() || project == null) {
            return;
        }
        specializedProjectSynchronizer.synchronize(project, "Grafo lógico del negocio actualizado");
        refreshActiveOutputState();
    }
    public void requestAddEntityTool() { conceptualModelCommands.requestAddEntityTool(); }
    public void requestAddAttributeToSelectedEntity() { conceptualModelCommands.requestAddAttributeToSelectedEntity(); }
    public void requestAddRelationshipTool() { conceptualModelCommands.requestAddRelationshipTool(); }
    public void requestDuplicateSelectedEntity() { conceptualModelCommands.requestDuplicateSelectedEntity(); }
    public void requestRemoveSelectedElement() { conceptualModelCommands.requestRemoveSelectedElement(); }
    public void requestAddDataDictionaryEntity() { dataDictionaryCommands.requestAddEntity(); }
    public void requestAddDataDictionaryField() { dataDictionaryCommands.requestAddField(); }
    public void requestRemoveDataDictionaryItem() { dataDictionaryCommands.requestRemoveItem(); }
    public void requestValidateDataDictionary() { dataDictionaryCommands.requestValidate(); }
    public void requestExportPdf() { exportCommandHandler.requestExportPdf(); }
    public void requestExportDataDictionaryPdf() { requestExportPdf(); }
    public void requestAddModuleMapModule() { moduleMapCommands.requestAddModule(); }
    public void requestAddModuleMapSubmodule() { moduleMapCommands.requestAddSubmodule(); }
    public void requestAddModuleMapDependency() { moduleMapCommands.requestAddDependency(); }
    public void requestRemoveModuleMapItem() { moduleMapCommands.requestRemoveItem(); }
    public void requestValidateModuleMap() { moduleMapCommands.requestValidate(); }
    public void requestValidateProject() { projectValidationCoordinator.validateActiveProject(diagramCommandHandler::requestValidateProject); }
    public void requestShowLogicalBusinessStructure() { logicalBusinessViewModel.requestSideDockModule(SideDockModuleId.SECTIONS); }
    public void requestShowLogicalBusinessProperties() { logicalBusinessViewModel.requestSideDockModule(SideDockModuleId.PROPERTIES); }
    public void requestShowLogicalBusinessValidation() { logicalBusinessViewModel.requestSideDockModule(SideDockModuleId.VALIDATION); }
    public void requestShowLogicalBusinessTraceability() { logicalBusinessViewModel.requestSideDockModule(SideDockModuleId.TRACEABILITY); }
    public void requestShowLogicalBusinessHelp() { logicalBusinessViewModel.requestSideDockModule(SideDockModuleId.HELP); }
    public void requestRegenerateLayout() {
        DiagramTypeId activeType = activeProjectForOutput().map(project -> project.metadata().diagramTypeId()).orElse(null);
        if (DiagramTypeId.ADMIN_MODULE_MAP.equals(activeType) && moduleMapViewModel.active()) { moduleMapCommands.requestRegenerateLayout(); return; }
        if (DiagramTypeId.UML_CLASS.equals(activeType) && umlClassDiagramViewModel.active()) { umlClassCommands.requestRegenerateLayout(); return; }
        boolean behaviorType = DiagramTypeId.UML_USE_CASE.equals(activeType) || DiagramTypeId.BPMN_BASIC.equals(activeType)
                || DiagramTypeId.OPERATIONAL_FLOW.equals(activeType) || DiagramTypeId.UML_ACTIVITY.equals(activeType)
                || DiagramTypeId.UML_STATE.equals(activeType) || DiagramTypeId.UML_SEQUENCE.equals(activeType);
        if (behaviorType && behaviorDiagramViewModel.active()) { behaviorDiagramCommands.requestRegenerateLayout(); return; }
        if ((DiagramTypeId.C4_CONTEXT.equals(activeType) || DiagramTypeId.C4_CONTAINERS.equals(activeType))
                && architectureDiagramViewModel.active()) { architectureDiagramCommands.requestRegenerateLayout(); return; }
        if (DiagramTypeId.FREE_GRAPH.equals(activeType) && freeGraphViewModel.active()) { freeGraphCommands.requestRegenerateLayout(); return; }
        if (DiagramTypeId.LOGICAL_BUSINESS_GRAPH.equals(activeType) && logicalBusinessGraphViewModel.active()) {
            DiagramProject snapshot = logicalBusinessGraphViewModel.currentProject();
            graphAutoLayoutCoordinator.runAdaptive(logicalBusinessGraphViewModel.currentDocument().nodes().size(), 20,
                    () -> logicalBusinessGraphViewModel.reorganizeLayout(), "Autoorganizando grafo lógico…",
                    () -> new VisualLayoutService().regenerateVisualLayout(snapshot),
                    updated -> logicalBusinessGraphViewModel.applyReorganizedProject(snapshot, updated), "Grafo lógico autoorganizado.");
            return;
        }
        if (activeType != null && !DiagramTypeId.CONCEPTUAL_MODEL.equals(activeType)) {
            shellState.updateStatus("Autoorganización no disponible para el artefacto activo."); return;
        }
        diagramCommandHandler.requestRegenerateLayout();
    }

    public void requestDeleteSelectedBendPoint() {
        Optional<DiagramProject> activeProject = activeProjectForOutput();
        if (activeProject.isPresent() && !DiagramTypeId.CONCEPTUAL_MODEL.equals(activeProject.get().metadata().diagramTypeId())) {
            specializedWorkspaces.deleteSelectedBendPoint(activeProject.get());
            return;
        }
        conceptualModelCommands.requestDeleteSelectedBendPoint();
    }
    public void requestZoomIn() { viewCommandHandler.requestZoomIn(); }
    public void requestZoomOut() { viewCommandHandler.requestZoomOut(); }
    public void requestResetZoom() { viewCommandHandler.requestResetZoom(); }
    public void requestFitToContent() {
        Optional<DiagramProject> activeProject = activeProjectForOutput();
        if (activeProject.isPresent() && !DiagramTypeId.CONCEPTUAL_MODEL.equals(activeProject.get().metadata().diagramTypeId())
                && specializedWorkspaces.fitActiveDiagram(activeProject.get())) {
            shellState.updateStatus("Vista ajustada al contenido del diagrama activo."); return;
        }
        viewCommandHandler.requestFitToContent();
    }
    public void requestCenterDiagram() {
        Optional<DiagramProject> activeProject = activeProjectForOutput();
        if (activeProject.isPresent() && !DiagramTypeId.CONCEPTUAL_MODEL.equals(activeProject.get().metadata().diagramTypeId())
                && specializedWorkspaces.centerActiveDiagram(activeProject.get())) {
            shellState.updateStatus("Vista centrada en el diagrama activo sin cambiar el zoom."); return;
        }
        viewCommandHandler.requestCenterDiagram();
    }
    public void requestBringSelectionToFront() { visualLayerOrderCommands.bringSelectionToFront(); }
    public void requestSendSelectionToBack() { visualLayerOrderCommands.sendSelectionToBack(); }
    public void requestRaiseSelectionLayer() { visualLayerOrderCommands.raiseSelectionLayer(); }
    public void requestLowerSelectionLayer() { visualLayerOrderCommands.lowerSelectionLayer(); }
    public void requestGrowSelectedVisualElement() { visualNodeSizeCommands.growSelection(); }
    public void requestShrinkSelectedVisualElement() { visualNodeSizeCommands.shrinkSelection(); }
    public void requestActivateVisualCommentTool() {
        Optional<DiagramProject> activeProject = activeProjectForOutput();
        if (activeProject.isPresent() && specializedWorkspaces.activateVisualCommentTool(activeProject.get())) {
            return;
        }
        shellState.updateStatus("Comentario visual disponible solo en diagramas visuales editables.");
    }
    public void requestCenterSelection() {
        viewCommandHandler.requestCenterSelection();
    }
    public void requestSelectAllElements() {
        viewCommandHandler.requestSelectAllElements();
    }
    public void requestClearSelection() {
        viewCommandHandler.requestClearSelection();
    }
    public void requestSwitchNotation(NotationType notationType) {
        diagramCommandHandler.requestSwitchNotation(notationType);
    }
    private boolean confirmBeforeReplacingProject(String actionDescription) {
        return unsavedChangesDialog.confirmBefore(actionDescription);
    }
    private boolean saveCurrentProject() {
        return projectSaveCoordinator.saveCurrentProject();
    }
    private boolean saveCurrentProjectWithDialog(boolean saveAs) {
        return projectSaveCoordinator.saveCurrentProjectWithDialog(saveAs);
    }
    private DiagramProject currentProjectForSaving(ProjectSession session) {
        if (session == null || session.isPlaceholder()) {
            return null;
        }
        if (session.tabId.equals(projectSessionCoordinator.activeProjectTabId())) {
            return currentProjectFromActiveEditor().orElse(session.project);
        }
        return session.project;
    }
    public void synchronizeUmlClassDiagramEdit(DiagramProject updatedProject) {
        umlClassCommands.synchronizeEdit(updatedProject);
    }
    public void requestAddUmlModule() { umlClassCommands.requestAddModule(); }
    public void requestAddUmlClass() { umlClassCommands.requestAddClass(); }
    public void requestAddUmlInterface() { umlClassCommands.requestAddInterface(); }
    public void requestAddUmlEnum() { umlClassCommands.requestAddEnum(); }
    public void requestAddUmlAttribute() { umlClassCommands.requestAddAttribute(); }
    public void requestAddUmlMethod() { umlClassCommands.requestAddMethod(); }
    public void requestAddUmlRelation() { umlClassCommands.requestAddRelation(); }
    public void requestRemoveUmlItem() { umlClassCommands.requestRemoveItem(); }
    public void requestOpenSelectedUmlSourceFile() { umlClassCommands.requestOpenSelectedSourceFile(); }
    public void requestValidateUmlClassDiagram() { umlClassCommands.requestValidate(); }
    public void synchronizeRolesPermissionsEdit(DiagramProject updatedProject) {
        administrativeWorkspaceCommands.synchronizeRolesPermissionsEdit(updatedProject);
    }
    public void synchronizeScreenFlowEdit(DiagramProject updatedProject) {
        administrativeWorkspaceCommands.synchronizeScreenFlowEdit(updatedProject);
    }
    public void synchronizeWireframeEdit(DiagramProject updatedProject) {
        administrativeWorkspaceCommands.synchronizeWireframeEdit(updatedProject);
    }
    public void requestAddRole() { administrativeWorkspaceCommands.requestAddRole(); }
    public void requestAddPermission() { administrativeWorkspaceCommands.requestAddPermission(); }
    public void requestAddPermissionAssignment() { administrativeWorkspaceCommands.requestAddPermissionAssignment(); }
    public void requestRemoveRolesPermissionsItem() { administrativeWorkspaceCommands.requestRemoveRolesPermissionsItem(); }
    public void requestValidateRolesPermissions() { administrativeWorkspaceCommands.requestValidateRolesPermissions(); }
    public void requestAddScreen() { administrativeWorkspaceCommands.requestAddScreen(); }
    public void requestAddScreenTransition() { administrativeWorkspaceCommands.requestAddScreenTransition(); }
    public void requestRemoveScreenFlowItem() { administrativeWorkspaceCommands.requestRemoveScreenFlowItem(); }
    public void requestValidateScreenFlow() { administrativeWorkspaceCommands.requestValidateScreenFlow(); }
    public void requestAddWireframeScreen() { administrativeWorkspaceCommands.requestAddWireframeScreen(); }
    public void requestAddWireframeSection() { administrativeWorkspaceCommands.requestAddWireframeSection(); }
    public void requestAddWireframeForm() { administrativeWorkspaceCommands.requestAddWireframeForm(); }
    public void requestAddWireframeTable() { administrativeWorkspaceCommands.requestAddWireframeTable(); }
    public void requestAddWireframeField() { administrativeWorkspaceCommands.requestAddWireframeField(); }
    public void requestAddWireframeButton() { administrativeWorkspaceCommands.requestAddWireframeButton(); }
    public void requestRemoveWireframeItem() { administrativeWorkspaceCommands.requestRemoveWireframeItem(); }
    public void requestValidateWireframe() { administrativeWorkspaceCommands.requestValidateWireframe(); }
    public void requestApplyWireframeTemplate(WireframeScreenTemplateKind templateKind) {
        administrativeWorkspaceCommands.requestApplyWireframeTemplate(templateKind);
    }
    public void synchronizeBehaviorDiagramEdit(DiagramProject updatedProject) {
        behaviorDiagramCommands.synchronizeEdit(updatedProject);
    }
    public void requestAddBpmnStart() { behaviorDiagramCommands.requestAddBpmnStart(); }
    public void requestAddBpmnActivity() { behaviorDiagramCommands.requestAddBpmnActivity(); }
    public void requestAddBpmnDecision() { behaviorDiagramCommands.requestAddBpmnDecision(); }
    public void requestAddBpmnEnd() { behaviorDiagramCommands.requestAddBpmnEnd(); }
    public void requestAddBpmnLane() { behaviorDiagramCommands.requestAddBpmnLane(); }
    public void requestAddUseCaseActor() { behaviorDiagramCommands.requestAddUseCaseActor(); }
    public void requestAddUseCase() { behaviorDiagramCommands.requestAddUseCase(); }
    public void requestAddUseCaseSystem() { behaviorDiagramCommands.requestAddUseCaseSystem(); }
    public void requestAddUmlAction() { behaviorDiagramCommands.requestAddUmlAction(); }
    public void requestAddUmlDecision() { behaviorDiagramCommands.requestAddUmlDecision(); }
    public void requestAddUmlInitialState() { behaviorDiagramCommands.requestAddUmlInitialState(); }
    public void requestAddUmlFinalState() { behaviorDiagramCommands.requestAddUmlFinalState(); }
    public void requestAddSequenceParticipant() { behaviorDiagramCommands.requestAddSequenceParticipant(); }
    public void requestAddSequenceActivation() { behaviorDiagramCommands.requestAddSequenceActivation(); }
    public void requestAddSequenceFragment() { behaviorDiagramCommands.requestAddSequenceFragment(); }
    public void requestAddState() { behaviorDiagramCommands.requestAddState(); }
    public void requestAddBehaviorFlow() { behaviorDiagramCommands.requestAddBehaviorFlow(); }
    public void requestAddBehaviorNote() { behaviorDiagramCommands.requestAddBehaviorNote(); }
    public void requestAddUseCaseAssociation() { behaviorDiagramCommands.requestAddUseCaseAssociation(); }
    public void requestAddUseCaseInclude() { behaviorDiagramCommands.requestAddUseCaseInclude(); }
    public void requestAddUseCaseExtend() { behaviorDiagramCommands.requestAddUseCaseExtend(); }
    public void requestAddUseCaseGeneralization() { behaviorDiagramCommands.requestAddUseCaseGeneralization(); }
    public void requestAddSequenceMessage() { behaviorDiagramCommands.requestAddSequenceMessage(); }
    public void requestAddSequenceReturnMessage() { behaviorDiagramCommands.requestAddSequenceReturnMessage(); }
    public void requestAddStateTransition() { behaviorDiagramCommands.requestAddStateTransition(); }
    public void requestRemoveBehaviorItem() { behaviorDiagramCommands.requestRemoveItem(); }
    public void requestValidateBehaviorDiagram() { behaviorDiagramCommands.requestValidate(); }
    public void synchronizeArchitectureDiagramEdit(DiagramProject updatedProject) {
        architectureDiagramCommands.synchronizeEdit(updatedProject);
    }
    public void requestAddC4Person() { architectureDiagramCommands.requestAddC4Person(); }
    public void requestAddC4System() { architectureDiagramCommands.requestAddC4System(); }
    public void requestAddC4ExternalSystem() { architectureDiagramCommands.requestAddC4ExternalSystem(); }
    public void requestAddC4Boundary() { architectureDiagramCommands.requestAddC4Boundary(); }
    public void requestAddC4Container() { architectureDiagramCommands.requestAddC4Container(); }
    public void requestAddC4Application() { architectureDiagramCommands.requestAddC4Application(); }
    public void requestAddC4Api() { architectureDiagramCommands.requestAddC4Api(); }
    public void requestAddArchitectureDatabase() { architectureDiagramCommands.requestAddArchitectureDatabase(); }
    public void requestAddArchitectureExternalService() { architectureDiagramCommands.requestAddArchitectureExternalService(); }
    public void requestAddDeploymentEnvironment() { architectureDiagramCommands.requestAddDeploymentEnvironment(); }
    public void requestAddDeploymentServer() { architectureDiagramCommands.requestAddDeploymentServer(); }
    public void requestAddDeploymentClient() { architectureDiagramCommands.requestAddDeploymentClient(); }
    public void requestAddDeploymentService() { architectureDiagramCommands.requestAddDeploymentService(); }
    public void requestAddDeploymentNetwork() { architectureDiagramCommands.requestAddDeploymentNetwork(); }
    public void requestAddDeploymentArtifact() { architectureDiagramCommands.requestAddDeploymentArtifact(); }
    public void requestAddArchitectureUses() { architectureDiagramCommands.requestAddArchitectureUses(); }
    public void requestAddArchitectureDependency() { architectureDiagramCommands.requestAddArchitectureDependency(); }
    public void requestAddArchitectureIntegration() { architectureDiagramCommands.requestAddArchitectureIntegration(); }
    public void requestAddArchitectureCall() { architectureDiagramCommands.requestAddArchitectureCall(); }
    public void requestAddArchitectureReadsWrites() { architectureDiagramCommands.requestAddArchitectureReadsWrites(); }
    public void requestAddDeploymentConnection() { architectureDiagramCommands.requestAddDeploymentConnection(); }
    public void requestAddDeploymentHosting() { architectureDiagramCommands.requestAddDeploymentHosting(); }
    public void requestAddDeploymentTarget() { architectureDiagramCommands.requestAddDeploymentTarget(); }
    public void requestRemoveArchitectureItem() { architectureDiagramCommands.requestRemoveItem(); }
    public void requestValidateArchitectureDiagram() { architectureDiagramCommands.requestValidate(); }
    public void synchronizeFreeGraphEdit(DiagramProject updatedProject) {
        freeGraphCommands.synchronizeEdit(updatedProject);
    }
    public void requestActivateFreeGraphSelectTool() { freeGraphCommands.requestActivateSelectTool(); }
    public void requestActivateFreeGraphAddNodeTool() { freeGraphCommands.requestActivateAddNodeTool(); }
    public void requestActivateFreeGraphAddEdgeTool() { freeGraphCommands.requestActivateAddEdgeTool(); }
    public void requestAddFreeGraphNode() { freeGraphCommands.requestAddNode(); }
    public void requestAddFreeGraphEdge() { freeGraphCommands.requestAddEdge(); }
    public void requestRemoveFreeGraphItem() { freeGraphCommands.requestRemoveItem(); }
    public void requestValidateFreeGraph() { freeGraphCommands.requestValidate(); }
    public void requestTransferVisualSelection() {
        visualSelectionTransferCoordinator.requestTransferVisualSelection();
    }
    public void requestExportSvg() { exportCommandHandler.requestExportSvg(); }
    public void requestExportMarkdown() { exportCommandHandler.requestExportMarkdown(); }
    public void requestExportClientBatch() { clientBatchExportCoordinator.requestExportClientBatch(); }
    public void requestExportPng() { exportCommandHandler.requestExportPng(); }
    public void showPlaceholder(String message) { shellState.updateStatus(message); }
}
