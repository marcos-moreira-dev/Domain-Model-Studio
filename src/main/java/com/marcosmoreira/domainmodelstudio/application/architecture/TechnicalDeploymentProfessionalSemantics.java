package com.marcosmoreira.domainmodelstudio.application.architecture;

import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdge;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNode;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNodeKind;
import java.util.Locale;

/**
 * Reglas de higiene semántica para diagramas de despliegue técnico.
 *
 * <p>Despliegue técnico responde dónde corre el sistema y cómo se conecta:
 * ambientes, equipos cliente, servidores, servicios, bases de datos, redes y
 * artefactos. No debe convertirse en un C4 de contenedores ni en una lista de
 * notas administrativas disfrazadas de nodos.</p>
 */
public final class TechnicalDeploymentProfessionalSemantics {

    public boolean isDeploymentRuntimeNode(ArchitectureNode node) {
        if (node == null) {
            return false;
        }
        return switch (node.kind()) {
            case ENVIRONMENT, CLIENT, SERVER, SERVICE, DATABASE, NETWORK, ARTIFACT -> true;
            default -> false;
        };
    }

    public boolean isC4Abstraction(ArchitectureNode node) {
        if (node == null) {
            return false;
        }
        return switch (node.kind()) {
            case PERSON, SOFTWARE_SYSTEM, EXTERNAL_SYSTEM, CONTAINER, APPLICATION, API, EXTERNAL_SERVICE -> true;
            default -> false;
        };
    }

    public boolean looksLikeOperationalNote(ArchitectureNode node) {
        String text = searchable(node);
        return containsAny(text,
                "credencial", "credenciales", "secreto", "secretos", "password", "contrasena", "contraseña",
                ".env", "variable de entorno", "variables de entorno", "fuera del repositorio",
                "testcontainers", "prueba automatizada", "pruebas automatizadas",
                "no debe", "no mezclar", "no versionar",
                "supuesto", "supuestos", "restriccion", "restricción", "consideracion", "consideración");
    }

    public boolean isEnvironmentToEnvironment(ArchitectureEdge edge, ArchitectureNode source, ArchitectureNode target) {
        return edge != null
                && source != null
                && target != null
                && source.kind() == ArchitectureNodeKind.ENVIRONMENT
                && target.kind() == ArchitectureNodeKind.ENVIRONMENT;
    }

    public boolean isHostDirectionSuspicious(ArchitectureEdge edge, ArchitectureNode source, ArchitectureNode target) {
        if (edge == null || source == null || target == null || edge.kind() != ArchitectureEdgeKind.HOSTS) {
            return false;
        }
        boolean sourceCanHost = source.kind() == ArchitectureNodeKind.SERVER || source.kind() == ArchitectureNodeKind.ENVIRONMENT;
        boolean targetCanBeHosted = target.kind() == ArchitectureNodeKind.SERVICE
                || target.kind() == ArchitectureNodeKind.DATABASE
                || target.kind() == ArchitectureNodeKind.ARTIFACT
                || target.kind() == ArchitectureNodeKind.NETWORK;
        return !sourceCanHost || !targetCanBeHosted;
    }

    public boolean isDeploysToDirectionSuspicious(ArchitectureEdge edge, ArchitectureNode source, ArchitectureNode target) {
        if (edge == null || source == null || target == null || edge.kind() != ArchitectureEdgeKind.DEPLOYS_TO) {
            return false;
        }
        boolean sourceDeployable = source.kind() == ArchitectureNodeKind.SERVICE
                || source.kind() == ArchitectureNodeKind.ARTIFACT
                || source.kind() == ArchitectureNodeKind.DATABASE;
        boolean targetRuntime = target.kind() == ArchitectureNodeKind.SERVER
                || target.kind() == ArchitectureNodeKind.ENVIRONMENT
                || target.kind() == ArchitectureNodeKind.CLIENT;
        return !sourceDeployable || !targetRuntime;
    }

    public String nodeGuidance(ArchitectureNode node) {
        if (isC4Abstraction(node)) {
            return "Despliegue técnico debe usar ambientes, clientes, servidores, servicios, bases, redes o artefactos; mueve abstracciones C4 a Contexto/Contenedores: "
                    + node.displayName();
        }
        if (looksLikeOperationalNote(node)) {
            return "Despliegue técnico no debe modelar credenciales, secretos, reglas de operación o pruebas como nodos; déjalos como Observaciones/Notas: "
                    + node.displayName();
        }
        return "";
    }

    private static String searchable(ArchitectureNode node) {
        if (node == null) {
            return "";
        }
        return normalize(String.join(" ",
                node.displayName(),
                node.kind() == null ? "" : node.kind().name(),
                node.technology(),
                node.description(),
                node.notes(),
                node.environment(),
                node.owner()));
    }

    private static boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(normalize(needle))) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.strip().toLowerCase(Locale.ROOT)
                .replace('á', 'a')
                .replace('é', 'e')
                .replace('í', 'i')
                .replace('ó', 'o')
                .replace('ú', 'u')
                .replace('ñ', 'n');
    }
}
