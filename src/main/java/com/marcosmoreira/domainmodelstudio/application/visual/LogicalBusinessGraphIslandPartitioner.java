package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphEdge;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNode;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphRelationKind;
import java.util.*;

/** Separa el supergrafo lógico en islas funcionales enraizadas por flujo. */
final class LogicalBusinessGraphIslandPartitioner {

    List<Island> partition(LogicalBusinessGraphDocument document) {
        Objects.requireNonNull(document, "document");
        Map<String, LogicalBusinessGraphNode> nodes = new TreeMap<>();
        document.nodes().forEach(node -> nodes.put(node.code(), node));
        List<String> flowRoots = nodes.values().stream()
                .filter(node -> node.kind() == LogicalBusinessGraphNodeKind.FLOW)
                .map(LogicalBusinessGraphNode::code).sorted().toList();
        if (flowRoots.isEmpty()) return componentIslands(document, nodes.keySet(), "componente");

        Map<String, String> owner = nearestFlowOwners(document, nodes, flowRoots);
        Map<String, Set<String>> groups = new TreeMap<>();
        flowRoots.forEach(root -> groups.put(root, new TreeSet<>(Set.of(root))));
        owner.forEach((node, root) -> groups.computeIfAbsent(root, ignored -> new TreeSet<>()).add(node));

        List<Island> result = new ArrayList<>();
        Set<String> macroNodes = nodes.values().stream()
                .filter(node -> node.kind() == LogicalBusinessGraphNodeKind.MACRO_FLOW)
                .map(LogicalBusinessGraphNode::code).collect(java.util.stream.Collectors.toCollection(TreeSet::new));
        if (!macroNodes.isEmpty()) result.add(new Island("panorama", "00|panorama", macroNodes));

        Map<String, String> macroByFlow = macroByFlow(document);
        groups.forEach((root, ids) -> result.add(new Island(
                "flujo:" + root,
                "10|" + macroByFlow.getOrDefault(root, "~") + '|' + root,
                ids)));

        Set<String> assigned = new HashSet<>(macroNodes);
        groups.values().forEach(assigned::addAll);
        Set<String> residual = new TreeSet<>(nodes.keySet());
        residual.removeAll(assigned);
        result.addAll(componentIslands(document, residual, "residual"));
        return result.stream().sorted(Comparator.comparing(Island::orderKey)).toList();
    }

    private static Map<String, String> nearestFlowOwners(
            LogicalBusinessGraphDocument document,
            Map<String, LogicalBusinessGraphNode> nodes,
            List<String> roots
    ) {
        Map<String, List<Arc>> adjacency = adjacency(document, nodes);
        Map<String, Best> best = new HashMap<>();
        PriorityQueue<Visit> queue = new PriorityQueue<>(Comparator
                .comparingDouble(Visit::distance).thenComparing(Visit::owner).thenComparing(Visit::node));
        roots.forEach(root -> { best.put(root, new Best(0.0, root)); queue.add(new Visit(root, root, 0.0)); });
        while (!queue.isEmpty()) {
            checkInterrupted();
            Visit visit = queue.remove();
            Best known = best.get(visit.node());
            if (known == null || !known.matches(visit)) continue;
            for (Arc arc : adjacency.getOrDefault(visit.node(), List.of())) {
                LogicalBusinessGraphNode target = nodes.get(arc.target());
                if (target == null || target.kind() == LogicalBusinessGraphNodeKind.MACRO_FLOW) continue;
                if (target.kind() == LogicalBusinessGraphNodeKind.FLOW && !target.code().equals(visit.owner())) continue;
                double candidateDistance = visit.distance() + arc.cost();
                Best candidate = new Best(candidateDistance, visit.owner());
                if (candidate.betterThan(best.get(arc.target()))) {
                    best.put(arc.target(), candidate);
                    queue.add(new Visit(arc.target(), visit.owner(), candidateDistance));
                }
            }
        }
        Map<String, String> result = new TreeMap<>();
        best.forEach((node, value) -> result.put(node, value.owner()));
        return result;
    }

    private static Map<String, List<Arc>> adjacency(
            LogicalBusinessGraphDocument document,
            Map<String, LogicalBusinessGraphNode> nodes
    ) {
        Map<String, List<Arc>> result = new HashMap<>();
        for (LogicalBusinessGraphEdge edge : document.edges()) {
            if (!nodes.containsKey(edge.sourceCode()) || !nodes.containsKey(edge.targetCode())) continue;
            double cost = relationCost(edge.relationKind());
            result.computeIfAbsent(edge.sourceCode(), ignored -> new ArrayList<>()).add(new Arc(edge.targetCode(), cost));
            result.computeIfAbsent(edge.targetCode(), ignored -> new ArrayList<>()).add(new Arc(edge.sourceCode(), cost));
        }
        result.values().forEach(arcs -> arcs.sort(Comparator.comparing(Arc::target).thenComparingDouble(Arc::cost)));
        return result;
    }

    private static double relationCost(LogicalBusinessGraphRelationKind kind) {
        return switch (kind) {
            case USES, EXECUTES, REQUIRES, PROTECTS, GUARANTEES, CREATES, MODIFIES, CONSULTS, GENERATES -> 1.0;
            case REUSES, APPLIES, ENABLES -> 1.45;
            case FEEDS -> 1.8;
            case DERIVES_IN -> 2.1;
            case BLOCKS -> 2.4;
            case DEPENDS_ON -> 2.7;
            case CONTAINS -> 3.2;
        };
    }

    private static Map<String, String> macroByFlow(LogicalBusinessGraphDocument document) {
        Map<String, String> result = new TreeMap<>();
        document.edges().stream()
                .filter(edge -> edge.relationKind() == LogicalBusinessGraphRelationKind.CONTAINS)
                .sorted(Comparator.comparing(LogicalBusinessGraphEdge::sourceCode)
                        .thenComparing(LogicalBusinessGraphEdge::targetCode))
                .forEach(edge -> result.putIfAbsent(edge.targetCode(), edge.sourceCode()));
        return result;
    }

    private static List<Island> componentIslands(
            LogicalBusinessGraphDocument document, Set<String> allowed, String prefix) {
        if (allowed.isEmpty()) return List.of();
        Map<String, Set<String>> neighbors = new TreeMap<>();
        allowed.forEach(id -> neighbors.put(id, new TreeSet<>()));
        for (LogicalBusinessGraphEdge edge : document.edges()) {
            if (!allowed.contains(edge.sourceCode()) || !allowed.contains(edge.targetCode())) continue;
            neighbors.get(edge.sourceCode()).add(edge.targetCode());
            neighbors.get(edge.targetCode()).add(edge.sourceCode());
        }
        List<Island> result = new ArrayList<>();
        Set<String> pending = new TreeSet<>(allowed);
        while (!pending.isEmpty()) {
            String seed = pending.iterator().next();
            Set<String> component = new TreeSet<>();
            ArrayDeque<String> queue = new ArrayDeque<>(List.of(seed));
            pending.remove(seed);
            while (!queue.isEmpty()) {
                String current = queue.removeFirst(); component.add(current);
                for (String neighbor : neighbors.getOrDefault(current, Set.of())) {
                    if (pending.remove(neighbor)) queue.addLast(neighbor);
                }
            }
            result.add(new Island(prefix + ':' + seed, "20|" + seed, component));
        }
        return result;
    }

    private static void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException("Layout cancelado");
    }

    record Island(String id, String orderKey, Set<String> nodeIds) {
        Island { nodeIds = Set.copyOf(nodeIds == null ? Set.of() : nodeIds); }
    }
    private record Arc(String target, double cost) { }
    private record Visit(String node, String owner, double distance) { }
    private record Best(double distance, String owner) {
        boolean matches(Visit visit) { return owner.equals(visit.owner()) && Math.abs(distance - visit.distance()) < 0.000001; }
        boolean betterThan(Best current) {
            return current == null || distance < current.distance - 0.000001
                    || Math.abs(distance - current.distance) < 0.000001 && owner.compareTo(current.owner) < 0;
        }
    }
}
