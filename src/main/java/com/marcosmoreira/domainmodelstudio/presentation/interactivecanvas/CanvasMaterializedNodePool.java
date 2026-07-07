package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import javafx.scene.Node;

/**
 * Pool acotado de nodos JavaFX reutilizables entre desplazamientos del viewport.
 *
 * <p>La huella permite invalidar solo tarjetas cuyo descriptor, layout, selección o estilo
 * cambió. Un pan puro conserva las instancias y evita reconstruir controles JavaFX.</p>
 */
final class CanvasMaterializedNodePool {
    private final Map<String, Entry> entries = new LinkedHashMap<>(32, 0.75f, true);
    private final int maximumEntries;

    CanvasMaterializedNodePool(int maximumEntries) {
        if (maximumEntries <= 0) {
            throw new IllegalArgumentException("maximumEntries debe ser positivo.");
        }
        this.maximumEntries = maximumEntries;
    }

    Acquisition acquire(String nodeId, String fingerprint, Supplier<Node> factory) {
        Entry existing = entries.get(nodeId);
        if (existing != null && existing.fingerprint().equals(fingerprint)) {
            return new Acquisition(existing.node(), true);
        }
        Node created = factory.get();
        entries.put(nodeId, new Entry(fingerprint, created));
        trimIfNeeded();
        return new Acquisition(created, false);
    }

    void retainKnownIds(Set<String> knownIds) {
        if (knownIds == null) {
            entries.clear();
            return;
        }
        entries.keySet().removeIf(id -> !knownIds.contains(id));
    }

    int size() {
        return entries.size();
    }

    private void trimIfNeeded() {
        while (entries.size() > maximumEntries) {
            String first = entries.keySet().iterator().next();
            entries.remove(first);
        }
    }

    record Acquisition(Node node, boolean reused) { }

    private record Entry(String fingerprint, Node node) { }
}
