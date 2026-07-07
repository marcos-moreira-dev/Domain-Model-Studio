package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CanvasAppearanceScopePolicyTest {

    private final CanvasAppearanceScopePolicy policy = new CanvasAppearanceScopePolicy();

    @Test
    void withoutSelectionTargetsEveryElementInTheEditedCategory() {
        List<String> targets = policy.targetElementIds(
                List.of("uml-use-case:a", "uml-use-case:b"),
                InteractiveCanvasSelection.empty(),
                false);

        assertEquals(List.of("uml-use-case:a", "uml-use-case:b"), targets);
    }

    @Test
    void nodeSelectionNarrowsCategoryStyleToSelectedNodesOnly() {
        InteractiveCanvasSelection selection = new InteractiveCanvasSelection(
                Set.of("uml-use-case:b", "uml-use-case:z"), Set.of(), null);

        List<String> targets = policy.targetElementIds(
                List.of("uml-use-case:a", "uml-use-case:b", "uml-use-case:c"),
                selection,
                false);

        assertEquals(List.of("uml-use-case:b"), targets);
    }

    @Test
    void connectorSelectionNarrowsConnectorCategoryOnly() {
        InteractiveCanvasSelection selection = new InteractiveCanvasSelection(
                Set.of(), Set.of("behavior-edge:relacion_2"), null);

        List<String> targets = policy.targetElementIds(
                List.of("behavior-edge:relacion_1", "behavior-edge:relacion_2"),
                selection,
                true);

        assertEquals(List.of("behavior-edge:relacion_2"), targets);
    }

    @Test
    void selectedElementFromAnotherCategoryDoesNotAccidentallyRestyleTheWholeCategory() {
        InteractiveCanvasSelection selection = new InteractiveCanvasSelection(
                Set.of("uml-use-case-actor:cajero"), Set.of(), null);

        List<String> targets = policy.targetElementIds(
                List.of("uml-use-case:confirmar-venta", "uml-use-case:consultar-inventario"),
                selection,
                false);

        assertTrue(targets.isEmpty());
    }

    @Test
    void statusNameDistinguishesSelectionFromCategoryMode() {
        assertEquals("la selección", policy.statusScopeName(
                new InteractiveCanvasSelection(Set.of("n1"), Set.of(), null), "Casos de uso"));
        assertEquals("casos de uso", policy.statusScopeName(InteractiveCanvasSelection.empty(), "Casos de uso"));
    }
}
