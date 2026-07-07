package com.marcosmoreira.domainmodelstudio.presentation.shell.tabs;

import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.SVGPath;

/** Icono propio de la pantalla de inicio: refugio visual con un pequeño grafo de dominio. */
final class HomeWorkspaceIconView {
    private HomeWorkspaceIconView() {
    }

    static Node create() {
        Pane root = new Pane();
        root.getStyleClass().add("editor-home-icon");
        root.setMinSize(18, 18);
        root.setPrefSize(18, 18);
        root.setMaxSize(18, 18);
        root.setMouseTransparent(true);

        SVGPath frame = new SVGPath();
        frame.setContent("M2.2 8.1 L9 2.5 L15.8 8.1 V15.5 H2.2 Z");
        frame.getStyleClass().add("editor-home-icon-frame");

        Line linkA = new Line(6.0, 9.4, 9.0, 11.9);
        Line linkB = new Line(9.0, 11.9, 12.2, 8.8);
        linkA.getStyleClass().add("editor-home-icon-link");
        linkB.getStyleClass().add("editor-home-icon-link");

        Circle nodeA = node(6.0, 9.4);
        Circle nodeB = node(9.0, 11.9);
        Circle nodeC = node(12.2, 8.8);

        root.getChildren().addAll(frame, linkA, linkB, nodeA, nodeB, nodeC);
        return root;
    }

    private static Circle node(double centerX, double centerY) {
        Circle circle = new Circle(centerX, centerY, 1.15);
        circle.getStyleClass().add("editor-home-icon-node");
        return circle;
    }
}
