package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Empaqueta componentes desconectadas sin destruir su jerarquía local.
 *
 * <p>Cada componente obtiene primero un layout jerárquico independiente. Después se mide con
 * tamaños reales de caja y se aplica best-fit shelf packing determinista. El objetivo es evitar
 * franjas enormes cuando hay muchas clases aisladas o varias subgráficas independientes.</p>
 */
public final class UmlClassSubgraphPackingPolicy {
    private static final double NODE_GAP_X = 96.0;
    private static final double LAYER_GAP_Y = 82.0;
    private static final double COMPONENT_PADDING = 28.0;
    private static final double COMPONENT_GAP_X = 110.0;
    private static final double COMPONENT_GAP_Y = 96.0;
    private static final double TARGET_ASPECT = 1.78;

    private final UmlClassPackageComponentPolicy componentsPolicy =
            new UmlClassPackageComponentPolicy();
    private final UmlClassProfessionalLocalLayoutPolicy localLayoutPolicy =
            new UmlClassProfessionalLocalLayoutPolicy();
    private final UmlClassProfessionalRelationPolicy relationPolicy =
            new UmlClassProfessionalRelationPolicy();
    private final UmlClassSemanticRoleClassifier roleClassifier =
            new UmlClassSemanticRoleClassifier();

    public UmlClassScalablePackingPlan plan(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations,
            Map<String, UmlClassBoxMetrics> metricsByClassId
    ) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        Map<String, UmlClassBoxMetrics> safeMetrics = metricsByClassId == null ? Map.of() : metricsByClassId;
        if (safeClasses.isEmpty()) return UmlClassScalablePackingPlan.empty();

        Map<String, UmlClassNode> classById = new HashMap<>();
        safeClasses.forEach(node -> classById.put(node.id(), node));
        List<UmlClassDisconnectedComponent> components = componentsPolicy.analyze(safeClasses, safeRelations);
        ArrayList<ComponentDraft> drafts = new ArrayList<>();
        for (UmlClassDisconnectedComponent component : components) {
            drafts.add(layoutComponent(component, classById, safeRelations, safeMetrics));
        }
        List<ComponentDraft> packingOrder = drafts.stream().sorted(componentPackingOrder()).toList();
        double targetWidth = targetWidth(packingOrder);
        List<PackedDraft> packed = packShelves(packingOrder, targetWidth);
        Set<String> knownClassIds = classById.keySet();
        int internalRelationCount = (int) safeRelations.stream()
                .filter(relation -> knownClassIds.contains(relation.sourceClassId()))
                .filter(relation -> knownClassIds.contains(relation.targetClassId()))
                .count();
        return materialize(packed, internalRelationCount);
    }

    private ComponentDraft layoutComponent(
            UmlClassDisconnectedComponent component,
            Map<String, UmlClassNode> classById,
            List<UmlClassRelation> relations,
            Map<String, UmlClassBoxMetrics> metricsByClassId
    ) {
        Set<String> memberIds = new HashSet<>(component.classIds());
        List<UmlClassNode> members = component.classIds().stream().map(classById::get).filter(Objects::nonNull).toList();
        List<UmlClassRelation> internalRelations = relations.stream()
                .filter(relation -> memberIds.contains(relation.sourceClassId()))
                .filter(relation -> memberIds.contains(relation.targetClassId()))
                .sorted(Comparator.comparingInt(relationPolicy::priorityOf)
                        .thenComparing(UmlClassRelation::id))
                .toList();
        List<List<String>> semanticLayers = localLayoutPolicy.layersFor(members, internalRelations);

        LinkedHashMap<String, LocalPlacement> local = new LinkedHashMap<>();
        double y = COMPONENT_PADDING;
        double maxRight = COMPONENT_PADDING;
        for (int level = 0; level < semanticLayers.size(); level++) {
            List<String> layer = semanticLayers.get(level);
            double x = COMPONENT_PADDING;
            double layerHeight = 0.0;
            for (int slot = 0; slot < layer.size(); slot++) {
                String classId = layer.get(slot);
                UmlClassBoxMetrics metrics = metricFor(classId, metricsByClassId);
                local.put(classId, new LocalPlacement(x, y, level, slot));
                x += metrics.width() + NODE_GAP_X;
                layerHeight = Math.max(layerHeight, metrics.height());
                maxRight = Math.max(maxRight, x - NODE_GAP_X + COMPONENT_PADDING);
            }
            y += layerHeight + LAYER_GAP_Y;
        }
        // Defensa para entradas parciales: ninguna clase puede perderse por un plan jerárquico incompleto.
        for (String classId : component.classIds()) {
            if (local.containsKey(classId)) continue;
            UmlClassBoxMetrics metrics = metricFor(classId, metricsByClassId);
            local.put(classId, new LocalPlacement(COMPONENT_PADDING, y, local.size(), 0));
            y += metrics.height() + LAYER_GAP_Y;
            maxRight = Math.max(maxRight, metrics.width() + COMPONENT_PADDING * 2.0);
        }
        double height = Math.max(COMPONENT_PADDING * 2.0,
                y - (local.isEmpty() ? 0.0 : LAYER_GAP_Y) + COMPONENT_PADDING);
        String packageKey = members.stream()
                .map(UmlClassNode::packageName)
                .map(UmlClassSubgraphPackingPolicy::normalize)
                .sorted()
                .findFirst()
                .orElse("");
        int semanticRank = members.stream()
                .map(roleClassifier::classify)
                .mapToInt(UmlClassSemanticRole::layoutRank)
                .min()
                .orElse(UmlClassSemanticRole.UNKNOWN.layoutRank());
        return new ComponentDraft(component, local, maxRight, height, packageKey, semanticRank);
    }

    private static List<PackedDraft> packShelves(List<ComponentDraft> drafts, double targetWidth) {
        ArrayList<Shelf> shelves = new ArrayList<>();
        ArrayList<PackedDraft> packed = new ArrayList<>();
        for (ComponentDraft draft : drafts) {
            Shelf shelf = bestShelf(shelves, draft, targetWidth);
            if (shelf == null) {
                double y = shelves.isEmpty() ? 0.0
                        : shelves.get(shelves.size() - 1).y + shelves.get(shelves.size() - 1).height + COMPONENT_GAP_Y;
                shelf = new Shelf(y, draft.height, 0.0);
                shelves.add(shelf);
            }
            double x = shelf.usedWidth;
            packed.add(new PackedDraft(draft, x, shelf.y));
            shelf.usedWidth += draft.width + COMPONENT_GAP_X;
            shelf.height = Math.max(shelf.height, draft.height);
        }
        return List.copyOf(packed);
    }

    private static Shelf bestShelf(List<Shelf> shelves, ComponentDraft draft, double targetWidth) {
        Shelf best = null;
        double bestWaste = Double.MAX_VALUE;
        for (Shelf shelf : shelves) {
            // Una shelf creada no crece en altura: evita empujar visualmente filas ya materializadas.
            if (draft.height > shelf.height + 1.0e-9) continue;
            double required = shelf.usedWidth + draft.width;
            if (required > targetWidth && shelf.usedWidth > 0.0) continue;
            double waste = Math.max(0.0, targetWidth - required);
            if (waste < bestWaste) {
                bestWaste = waste;
                best = shelf;
            }
        }
        return best;
    }

    private static UmlClassScalablePackingPlan materialize(List<PackedDraft> packed, int relationCount) {
        List<PackedDraft> visualOrder = packed.stream()
                .sorted(Comparator.comparingDouble(PackedDraft::y)
                        .thenComparingDouble(PackedDraft::x)
                        .thenComparing(item -> item.draft.component.id()))
                .toList();
        LinkedHashMap<String, UmlClassPackedPlacement> placements = new LinkedHashMap<>();
        ArrayList<UmlClassPackedComponent> components = new ArrayList<>();
        double width = 0.0;
        double height = 0.0;
        int componentIndex = 0;
        for (PackedDraft item : visualOrder) {
            ComponentDraft draft = item.draft;
            components.add(new UmlClassPackedComponent(
                    draft.component.id(), draft.component.classIds(), item.x, item.y, draft.width, draft.height));
            for (Map.Entry<String, LocalPlacement> entry : draft.local.entrySet()) {
                LocalPlacement local = entry.getValue();
                placements.put(entry.getKey(), new UmlClassPackedPlacement(
                        item.x + local.x,
                        item.y + local.y,
                        draft.component.id(),
                        componentIndex,
                        local.level,
                        local.slot));
            }
            width = Math.max(width, item.x + draft.width);
            height = Math.max(height, item.y + draft.height);
            componentIndex++;
        }
        return new UmlClassScalablePackingPlan(
                placements, components, width, height, placements.size(), relationCount);
    }

    private static Comparator<ComponentDraft> componentPackingOrder() {
        // La altura decreciente preserva el packing equilibrado de 055/066. A igualdad de
        // footprint, package y familia semántica sustituyen el antiguo desempate por ID.
        return Comparator
                .comparingDouble((ComponentDraft draft) -> -draft.height)
                .thenComparing((ComponentDraft draft) -> draft.packageKey)
                .thenComparingInt(draft -> draft.semanticRank)
                .thenComparingDouble(draft -> -(draft.width * draft.height))
                .thenComparingDouble(draft -> -draft.width)
                .thenComparingInt(draft -> -draft.component.classCount())
                .thenComparing(draft -> draft.component.id());
    }

    private static double targetWidth(List<ComponentDraft> drafts) {
        double totalArea = 0.0;
        double widest = 0.0;
        for (ComponentDraft draft : drafts) {
            totalArea += (draft.width + COMPONENT_GAP_X) * (draft.height + COMPONENT_GAP_Y);
            widest = Math.max(widest, draft.width);
        }
        return Math.max(widest, Math.sqrt(Math.max(1.0, totalArea) * TARGET_ASPECT));
    }

    private static UmlClassBoxMetrics metricFor(String classId, Map<String, UmlClassBoxMetrics> metricsByClassId) {
        UmlClassBoxMetrics metrics = metricsByClassId.get(classId);
        return metrics == null ? new UmlClassBoxMetrics(240.0, 160.0, 0, 0) : metrics;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(java.util.Locale.ROOT);
    }

    private record LocalPlacement(double x, double y, int level, int slot) { }

    private record ComponentDraft(
            UmlClassDisconnectedComponent component,
            Map<String, LocalPlacement> local,
            double width,
            double height,
            String packageKey,
            int semanticRank
    ) { }

    private record PackedDraft(ComponentDraft draft, double x, double y) { }

    private static final class Shelf {
        private final double y;
        private double height;
        private double usedWidth;

        private Shelf(double y, double height, double usedWidth) {
            this.y = y;
            this.height = height;
            this.usedWidth = usedWidth;
        }
    }
}
