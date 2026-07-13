package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.profile.DiagramInteractionProfile;
import javafx.scene.Parent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/** Instala atajos transversales de portapapeles, comentarios y bendpoints. */
final class CanvasKeyboardShortcutInstaller {
    private CanvasKeyboardShortcutInstaller() {
    }

    static void install(
            Parent root,
            InteractiveCanvasAdapter adapter,
            DiagramInteractionProfile interactionProfile,
            CanvasBendPointController bendPointController,
            Runnable refreshPreservingViewport
    ) {
        root.setFocusTraversable(true);
        CanvasClipboardKeyboardInstaller.install(root, adapter, refreshPreservingViewport);
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE
                    && adapter instanceof CanvasRelationshipCreationPort relationshipPort
                    && relationshipPort.relationshipCreationActive()) {
                relationshipPort.cancelRelationshipCreation();
                refreshPreservingViewport.run();
                event.consume();
                return;
            }
            boolean deleteKey = event.getCode() == KeyCode.DELETE || event.getCode() == KeyCode.BACK_SPACE;
            if (deleteKey && adapter instanceof CanvasVisualCommentPort visualCommentPort
                    && visualCommentPort.deleteSelectedVisualComment()) {
                refreshPreservingViewport.run();
                event.consume();
                return;
            }
            if (deleteKey && interactionProfile.supportsBendPoints() && adapter.supportsBendPoints()
                    && adapter.selection().selectedBendPoint().isPresent()) {
                bendPointController.removeSelected();
                refreshPreservingViewport.run();
                event.consume();
            }
        });
    }
}
