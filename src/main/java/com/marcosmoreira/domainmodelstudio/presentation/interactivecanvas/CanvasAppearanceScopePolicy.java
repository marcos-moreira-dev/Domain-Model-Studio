package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Decide el alcance profesional de los cambios de apariencia del sidebar.
 *
 * <p>Regla UX: si hay selección activa de la misma fila, los cambios afectan únicamente
 * esos elementos seleccionados. Si no hay selección, o la selección es de otra
 * fila/categoría, la fila actúa como estilo por categoría y afecta a todos los
 * elementos de esa categoría (nunca queda bloqueada sin aplicar nada).</p>
 */
public final class CanvasAppearanceScopePolicy {

    public List<String> targetElementIds(
            List<String> categoryElementIds,
            InteractiveCanvasSelection selection,
            boolean connectorCategory
    ) {
        List<String> categoryIds = normalizeList(categoryElementIds);
        InteractiveCanvasSelection activeSelection = selection == null ? InteractiveCanvasSelection.empty() : selection;
        if (activeSelection.isEmpty()) {
            return categoryIds;
        }
        Set<String> selected = connectorCategory
                ? activeSelection.selectedConnectorIds()
                : activeSelection.selectedNodeIds();
        List<String> intersection = intersectionPreservingCategoryOrder(categoryIds, selected);
        return intersection.isEmpty() ? categoryIds : intersection;
    }

    public boolean usesSelectionScope(InteractiveCanvasSelection selection) {
        return selection != null && !selection.isEmpty();
    }

    public String statusScopeName(InteractiveCanvasSelection selection, String categoryLabel) {
        if (usesSelectionScope(selection)) {
            return "la selección";
        }
        String label = Objects.toString(categoryLabel, "categoría").strip().toLowerCase(java.util.Locale.ROOT);
        return label.isBlank() ? "la categoría" : label;
    }

    private static List<String> normalizeList(List<String> values) {
        List<String> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String value : values == null ? List.<String>of() : values) {
            String normalized = Objects.toString(value, "").strip();
            if (!normalized.isBlank() && seen.add(normalized)) {
                result.add(normalized);
            }
        }
        return List.copyOf(result);
    }

    private static List<String> intersectionPreservingCategoryOrder(List<String> categoryIds, Set<String> selectedIds) {
        Set<String> selected = new LinkedHashSet<>();
        for (String value : selectedIds == null ? Set.<String>of() : selectedIds) {
            String normalized = Objects.toString(value, "").strip();
            if (!normalized.isBlank()) {
                selected.add(normalized);
            }
        }
        List<String> result = new ArrayList<>();
        for (String id : categoryIds) {
            if (selected.contains(id)) {
                result.add(id);
            }
        }
        return List.copyOf(result);
    }
}
