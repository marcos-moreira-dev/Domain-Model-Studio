package com.marcosmoreira.domainmodelstudio.application.layout;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Ruteador ortogonal obstacle-aware.
 *
 * <p>La Tanda 054 reemplaza la secuencia fija de doglegs por una búsqueda determinista
 * sobre canales derivados de los bounds de obstáculos. La Tanda 072 añade una variante
 * por lotes con reservas de canal, separación de paralelas y trunks homogéneos.</p>
 */
public final class OrthogonalDiagramRoutingEngine {

    private final OrthogonalRouteCandidatePlanner candidatePlanner = new OrthogonalRouteCandidatePlanner();

    public List<BendPoint> route(
            NodeLayout source,
            NodeLayout target,
            AnchorSide sourceAnchor,
            AnchorSide targetAnchor,
            DiagramObstacleMap obstacleMap,
            AutoLayoutProfile profile
    ) {
        return bendPointsFromRoute(routePoints(
                source,
                target,
                sourceAnchor,
                targetAnchor,
                obstacleMap,
                profile,
                Set.of(),
                null,
                "",
                Set.of()));
    }

    /**
     * Calcula una ruta completa para ruteo coordinado de varias aristas.
     *
     * <p>{@code extraExcludedIds} permite atravesar únicamente contenedores que contienen
     * al origen o destino. {@code reservations} influye en el coste, pero nunca altera los
     * extremos ni el tipo semántico de la relación.</p>
     */
    public List<DiagramPoint> routePoints(
            NodeLayout source,
            NodeLayout target,
            AnchorSide sourceAnchor,
            AnchorSide targetAnchor,
            DiagramObstacleMap obstacleMap,
            AutoLayoutProfile profile,
            Set<DiagramElementId> extraExcludedIds,
            OrthogonalRouteReservationMap reservations,
            String semanticKind,
            Set<String> trunkKeys
    ) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        DiagramObstacleMap obstacles = obstacleMap == null
                ? DiagramObstacleMap.fromNodes(List.of())
                : obstacleMap;
        AutoLayoutProfile resolvedProfile = profile == null ? AutoLayoutProfile.chen(1) : profile;
        AnchorSide resolvedSourceAnchor = sourceAnchor == null || sourceAnchor == AnchorSide.AUTO
                ? LayoutAnchorResolver.sideFacing(source, target)
                : sourceAnchor;
        AnchorSide resolvedTargetAnchor = targetAnchor == null || targetAnchor == AnchorSide.AUTO
                ? LayoutAnchorResolver.sideFacing(target, source)
                : targetAnchor;
        DiagramPoint start = LayoutAnchorResolver.anchorPoint(source, resolvedSourceAnchor, target);
        DiagramPoint end = LayoutAnchorResolver.anchorPoint(target, resolvedTargetAnchor, source);
        Set<DiagramElementId> excluded = new LinkedHashSet<>();
        excluded.add(source.elementId());
        excluded.add(target.elementId());
        if (extraExcludedIds != null) excluded.addAll(extraExcludedIds);

        return candidatePlanner.bestRoute(
                start,
                end,
                obstacles,
                excluded,
                resolvedProfile.nodeMargin(),
                resolvedProfile.routeMargin(),
                reservations,
                semanticKind,
                trunkKeys == null ? Set.of() : trunkKeys);
    }

    public static List<BendPoint> bendPointsFromRoute(List<DiagramPoint> route) {
        if (route == null || route.size() <= 2) {
            return List.of();
        }
        List<BendPoint> bendPoints = new ArrayList<>();
        for (int index = 1; index < route.size() - 1; index++) {
            DiagramPoint point = route.get(index);
            bendPoints.add(BendPoint.of(point.x(), point.y()));
        }
        return List.copyOf(bendPoints);
    }
}
