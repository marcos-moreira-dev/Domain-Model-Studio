package com.marcosmoreira.domainmodelstudio.presentation.ux;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda019SequenceUseCaseRealUxSourceTest {

    @Test
    void sequenceMessagesExposeAThickTransparentHitLineForRealDragGestures() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/SequenceRenderKit.java"));

        assertAll(
                () -> assertTrue(source.contains("sequence-message-hit-line")),
                () -> assertTrue(source.contains("setStrokeWidth(28.0)")),
                () -> assertTrue(source.contains("new Group(hitLine, line, arrow, label)"))
        );
    }

    @Test
    void useCaseSelectionDoesNotPaintTheJavaFxContainerRectangle() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/css/behavior-diagram.css"));

        assertAll(
                () -> assertTrue(css.contains("behavior-canvas-primitive-node-use-case.behavior-canvas-primitive-node-selected")),
                () -> assertTrue(css.contains("-fx-border-color: transparent")),
                () -> assertTrue(css.contains("behavior-canvas-symbol-use-case"))
        );
    }
}
