package com.marcosmoreira.domainmodelstudio.presentation.shell.tabs;

import com.marcosmoreira.domainmodelstudio.application.catalog.DiagramCardinality;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.shell.EditorTabViewState;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Agrupa las pestañas abiertas según la cardinalidad del tipo: los tipos con múltiples
 * instancias se convierten en una colección (tipo arriba, instancias dentro); el resto
 * conserva su pestaña individual.
 */
public final class EditorTabCollections {

    private EditorTabCollections() {
    }

    /** Colección visible: una pestaña ordinaria o el tipo múltiple con sus instancias. */
    public record TabCollection(
            String key,
            String title,
            DiagramTypeId diagramTypeId,
            List<EditorTabViewState> tabs,
            boolean multiple
    ) {
        public TabCollection {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(title, "title");
            tabs = List.copyOf(Objects.requireNonNull(tabs, "tabs"));
        }
    }

    public static List<TabCollection> group(
            List<EditorTabViewState> tabs,
            Function<DiagramTypeId, String> typeDisplayName
    ) {
        Objects.requireNonNull(tabs, "tabs");
        Objects.requireNonNull(typeDisplayName, "typeDisplayName");
        Map<String, MutableCollection> byKey = new LinkedHashMap<>();
        for (EditorTabViewState tab : tabs) {
            DiagramTypeId type = tab.diagramTypeId();
            if (tab.home() || type == null
                    || DiagramCardinality.cardinality(type) != DiagramCardinality.Cardinality.MULTIPLE) {
                String key = "tab:" + tab.id();
                byKey.putIfAbsent(key, new MutableCollection(key, tab.title(), type, false));
                byKey.get(key).tabs.add(tab);
                continue;
            }
            String key = "type:" + type.value();
            MutableCollection collection = byKey.get(key);
            if (collection == null) {
                String displayName = typeDisplayName.apply(type);
                String title = displayName == null || displayName.isBlank() ? type.value() : displayName;
                collection = new MutableCollection(key, title, type, true);
                byKey.put(key, collection);
            }
            collection.tabs.add(tab);
        }
        List<TabCollection> result = new ArrayList<>(byKey.size());
        for (MutableCollection collection : byKey.values()) {
            result.add(new TabCollection(collection.key, collection.title, collection.diagramTypeId,
                    collection.tabs, collection.multiple));
        }
        return List.copyOf(result);
    }

    private static final class MutableCollection {
        private final String key;
        private final String title;
        private final DiagramTypeId diagramTypeId;
        private final boolean multiple;
        private final List<EditorTabViewState> tabs = new ArrayList<>();

        private MutableCollection(String key, String title, DiagramTypeId diagramTypeId, boolean multiple) {
            this.key = key;
            this.title = title;
            this.diagramTypeId = diagramTypeId;
            this.multiple = multiple;
        }
    }
}
