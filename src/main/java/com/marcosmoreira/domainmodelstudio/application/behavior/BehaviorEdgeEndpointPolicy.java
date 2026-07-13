package com.marcosmoreira.domainmodelstudio.application.behavior;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;

/** Valida extremos semánticos antes de crear una relación de comportamiento. */
final class BehaviorEdgeEndpointPolicy {

    void validate(BehaviorDiagramDocument document, BehaviorNode source, BehaviorNode target, BehaviorEdgeKind kind) {
        if (source == null || target == null) {
            throw new IllegalArgumentException("Selecciona elementos origen y destino existentes.");
        }
        if (source.kind() == BehaviorNodeKind.SYSTEM_BOUNDARY || target.kind() == BehaviorNodeKind.SYSTEM_BOUNDARY
                || source.kind() == BehaviorNodeKind.LANE || target.kind() == BehaviorNodeKind.LANE) {
            throw new IllegalArgumentException("Los límites y carriles contienen elementos; no son extremos de una relación.");
        }
        switch (kind) {
            case ASSOCIATION -> {
                if (!actorAndUseCase(source, target)) {
                    throw new IllegalArgumentException("Una asociación UML debe conectar un actor y un caso de uso.");
                }
            }
            case INCLUDE, EXTEND -> requireBoth(source, target, BehaviorNodeKind.USE_CASE,
                    "<<include>> y <<extend>> deben conectar casos de uso.");
            case GENERALIZATION -> {
                boolean actors = source.kind() == BehaviorNodeKind.ACTOR && target.kind() == BehaviorNodeKind.ACTOR;
                boolean useCases = source.kind() == BehaviorNodeKind.USE_CASE && target.kind() == BehaviorNodeKind.USE_CASE;
                if (!actors && !useCases) {
                    throw new IllegalArgumentException("La generalización debe conectar actores entre sí o casos de uso entre sí.");
                }
            }
            default -> { }
        }
        if (source.id().equals(target.id())
                && kind != BehaviorEdgeKind.MESSAGE
                && kind != BehaviorEdgeKind.ASYNC_MESSAGE) {
            throw new IllegalArgumentException("Esta relación necesita dos elementos diferentes.");
        }
    }

    private static boolean actorAndUseCase(BehaviorNode a, BehaviorNode b) {
        return (a.kind() == BehaviorNodeKind.ACTOR && b.kind() == BehaviorNodeKind.USE_CASE)
                || (a.kind() == BehaviorNodeKind.USE_CASE && b.kind() == BehaviorNodeKind.ACTOR);
    }

    private static void requireBoth(BehaviorNode a, BehaviorNode b, BehaviorNodeKind kind, String message) {
        if (a.kind() != kind || b.kind() != kind) throw new IllegalArgumentException(message);
    }
}
