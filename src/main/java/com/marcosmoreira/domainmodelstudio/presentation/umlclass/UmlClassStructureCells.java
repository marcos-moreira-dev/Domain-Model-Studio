package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassMember;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;

/** Celdas reutilizables del árbol/listas de estructura UML Clases. */
final class UmlClassStructureCells {

    private UmlClassStructureCells() {
    }

    static ListCell<UmlClassDiagramView> viewCell() {
        return new ViewCell();
    }

    static ListCell<UmlModuleGroup> moduleCell(UmlClassDiagramViewModel viewModel) {
        return new ModuleCell(viewModel);
    }

    static ListCell<UmlClassNode> classCell(UmlClassDiagramViewModel viewModel) {
        return new ClassCell(viewModel);
    }

    static ListCell<UmlClassMember> memberCell() {
        return new MemberCell();
    }

    private static final class ViewCell extends ListCell<UmlClassDiagramView> {
        @Override
        protected void updateItem(UmlClassDiagramView item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setTooltip(null);
                return;
            }
            setText(item.displayName());
            setTooltip(new Tooltip(item.displayName() + "\n" + item.description()));
        }
    }

    private static final class ModuleCell extends ListCell<UmlModuleGroup> {
        private final UmlClassDiagramViewModel viewModel;

        private ModuleCell(UmlClassDiagramViewModel viewModel) {
            this.viewModel = viewModel;
        }

        @Override
        protected void updateItem(UmlModuleGroup item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                clearCell();
                return;
            }
            VBox graphic = new VBox(3);
            graphic.getStyleClass().add("uml-class-structure-item");
            boolean collapsed = viewModel.isModuleEffectivelyCollapsed(item.id());
            Label title = new Label((collapsed ? "▸ " : "▾ ") + item.displayName());
            title.getStyleClass().add("uml-class-structure-item-title");
            title.setWrapText(true);
            Label path = new Label(item.path().isBlank() ? "Sin ruta/carpeta" : item.path());
            path.getStyleClass().add("uml-class-structure-item-meta");
            path.setWrapText(true);
            graphic.getChildren().addAll(title, path);
            setText(null);
            setGraphic(graphic);
            setTooltip(new Tooltip(item.displayName() + "\n" + path.getText()
                    + (collapsed ? "\nMódulo contraído" : "\nMódulo expandido")));
        }

        private void clearCell() {
            setText(null);
            setGraphic(null);
            setTooltip(null);
        }
    }

    private static final class ClassCell extends ListCell<UmlClassNode> {
        private final UmlClassDiagramViewModel viewModel;

        private ClassCell(UmlClassDiagramViewModel viewModel) {
            this.viewModel = viewModel;
        }

        @Override
        protected void updateItem(UmlClassNode item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                setTooltip(null);
                return;
            }
            VBox graphic = new VBox(3);
            graphic.getStyleClass().add("uml-class-structure-item");
            Label title = new Label(item.kind().displayName() + " · " + item.displayName());
            title.getStyleClass().add("uml-class-structure-item-title");
            title.setWrapText(true);
            Label module = new Label(viewModel.moduleLabel(item.moduleId()));
            module.getStyleClass().add("uml-class-structure-item-meta");
            module.setWrapText(true);
            graphic.getChildren().addAll(title, module);
            setText(null);
            setGraphic(graphic);
            setTooltip(new Tooltip(item.displayName() + "\n" + module.getText()));
        }
    }

    private static final class MemberCell extends ListCell<UmlClassMember> {
        @Override
        protected void updateItem(UmlClassMember item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                setTooltip(null);
                return;
            }
            String text = item.kind().displayName() + " · " + item.displayText();
            setText(text);
            setTooltip(new Tooltip(text));
        }
    }
}
