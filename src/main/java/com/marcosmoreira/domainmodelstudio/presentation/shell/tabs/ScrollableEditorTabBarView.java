package com.marcosmoreira.domainmodelstudio.presentation.shell.tabs;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.shell.EditorTabViewState;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Barra horizontal escrolleable para pestañas de proyectos abiertos.
 *
 * <p>Los tipos con cardinalidad múltiple se muestran como una colección en la fila superior;
 * al activarla aparece la subfila con sus instancias. El resto de pestañas queda como antes.</p>
 */
public final class ScrollableEditorTabBarView {

    private final ObservableList<EditorTabViewState> tabs;
    private final ReadOnlyStringProperty activeTabId;
    private final Consumer<String> activateTab;
    private final Consumer<String> closeTab;
    private final BiConsumer<String, String> reorderTabAfter;
    private final VBox root = new VBox();
    private final HBox collectionStrip = new HBox();
    private final ScrollPane collectionBar = new ScrollPane(collectionStrip);
    private final HBox instanceStrip = new HBox();
    private final ScrollPane instanceBar = new ScrollPane(instanceStrip);
    private final Map<String, String> lastActiveByCollection = new LinkedHashMap<>();
    private List<EditorTabCollections.TabCollection> currentCollections = List.of();

    public ScrollableEditorTabBarView(
            ObservableList<EditorTabViewState> tabs,
            ReadOnlyStringProperty activeTabId,
            Consumer<String> activateTab,
            Consumer<String> closeTab,
            BiConsumer<String, String> reorderTabAfter
    ) {
        this.tabs = Objects.requireNonNull(tabs, "tabs");
        this.activeTabId = Objects.requireNonNull(activeTabId, "activeTabId");
        this.activateTab = Objects.requireNonNull(activateTab, "activateTab");
        this.closeTab = Objects.requireNonNull(closeTab, "closeTab");
        this.reorderTabAfter = Objects.requireNonNull(reorderTabAfter, "reorderTabAfter");
        build();
    }

    public Parent getRoot() {
        return root;
    }

    public void refresh() {
        collectionStrip.getChildren().clear();
        instanceStrip.getChildren().clear();
        String activeId = activeTabId.get();
        currentCollections = EditorTabCollections.group(tabs, ScrollableEditorTabBarView::readableName);
        EditorTabCollections.TabCollection activeCollection = null;
        for (EditorTabCollections.TabCollection collection : currentCollections) {
            if (collection.tabs().stream().anyMatch(tab -> tab.id().equals(activeId))) {
                activeCollection = collection;
                break;
            }
        }
        for (EditorTabCollections.TabCollection collection : currentCollections) {
            boolean active = collection == activeCollection;
            if (collection.multiple()) {
                addCollectionCell(collection, active);
            } else {
                for (EditorTabViewState tab : collection.tabs()) {
                    addTabCell(collectionStrip, tab, tab.id().equals(activeId));
                }
            }
        }
        boolean showInstances = activeCollection != null && activeCollection.multiple();
        if (showInstances) {
            lastActiveByCollection.put(activeCollection.key(), activeId);
            for (EditorTabViewState tab : activeCollection.tabs()) {
                addTabCell(instanceStrip, tab, tab.id().equals(activeId));
            }
        }
        instanceBar.setVisible(showInstances);
        instanceBar.setManaged(showInstances);
        scrollCollectionIntoView(activeCollection);
        scrollInstanceIntoView(activeCollection, activeId, showInstances);
    }

    private void addCollectionCell(EditorTabCollections.TabCollection collection, boolean active) {
        boolean dirty = collection.tabs().stream().anyMatch(EditorTabViewState::dirty);
        EditorTabViewState synthetic = new EditorTabViewState(
                "group:" + collection.key(),
                collection.title() + (dirty ? " *" : ""),
                false,
                false,
                dirty,
                collection.diagramTypeId()
        );
        Consumer<String> activateCollection = ignored -> {
            String target = lastActiveByCollection.getOrDefault(collection.key(), collection.tabs().get(0).id());
            activateTab.accept(target);
        };
        collectionStrip.getChildren().add(new EditorTabCellView(
                synthetic, active, activateCollection, closeTab, (first, second) -> { }
        ).getRoot());
    }

    private void addTabCell(HBox strip, EditorTabViewState tab, boolean active) {
        strip.getChildren().add(new EditorTabCellView(
                tab, active, activateTab, closeTab, reorderTabAfter
        ).getRoot());
    }

    private void scrollCollectionIntoView(EditorTabCollections.TabCollection activeCollection) {
        int activeIndex = currentCollections.indexOf(activeCollection);
        double target = activeIndex <= 0 || currentCollections.size() <= 1
                ? 0.0
                : Math.min(1.0, activeIndex / (double) (currentCollections.size() - 1));
        Platform.runLater(() -> collectionBar.setHvalue(target));
    }

    private void scrollInstanceIntoView(
            EditorTabCollections.TabCollection activeCollection,
            String activeId,
            boolean showInstances
    ) {
        if (!showInstances) {
            return;
        }
        List<EditorTabViewState> instances = activeCollection.tabs();
        int activeIndex = 0;
        for (int index = 0; index < instances.size(); index++) {
            if (instances.get(index).id().equals(activeId)) {
                activeIndex = index;
                break;
            }
        }
        double target = instances.size() <= 1 ? 0.0 : Math.min(1.0, activeIndex / (double) (instances.size() - 1));
        Platform.runLater(() -> instanceBar.setHvalue(target));
    }

    private static String readableName(DiagramTypeId type) {
        String value = type.value().replace('-', ' ').replace('_', ' ').strip();
        if (value.isEmpty()) {
            return type.value();
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private void build() {
        root.getStyleClass().add("editor-tab-stack");
        configureScroll(collectionBar, collectionStrip);
        configureScroll(instanceBar, instanceStrip);
        instanceBar.setVisible(false);
        instanceBar.setManaged(false);
        root.getChildren().addAll(collectionBar, instanceBar);
        tabs.addListener((ListChangeListener<EditorTabViewState>) change -> refresh());
        activeTabId.addListener((observable, previous, current) -> refresh());
        refresh();
    }

    private static void configureScroll(ScrollPane bar, HBox strip) {
        bar.getStyleClass().add("editor-tab-scroll");
        strip.getStyleClass().add("editor-tab-bar");
        bar.setMinHeight(42.0);
        bar.setPrefHeight(42.0);
        bar.setMaxHeight(42.0);
        strip.setMinHeight(40.0);
        strip.setPrefHeight(40.0);
        strip.setMaxHeight(40.0);
        bar.setFitToHeight(true);
        bar.setFitToWidth(false);
        bar.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bar.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bar.setPannable(false);
        bar.addEventFilter(ScrollEvent.SCROLL, event -> {
            double delta = Math.abs(event.getDeltaX()) > Math.abs(event.getDeltaY())
                    ? event.getDeltaX()
                    : event.getDeltaY();
            if (Math.abs(delta) < 0.01) {
                return;
            }
            bar.setHvalue(Math.max(0.0, Math.min(1.0, bar.getHvalue() - delta / 900.0)));
            event.consume();
        });
    }
}
