package com.marcosmoreira.domainmodelstudio.application.architecture;

import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdge;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNode;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNodeKind;
import java.util.Locale;

/**
 * Reglas de higiene semántica para C4 Contenedores.
 *
 * <p>En C4, "contenedor" significa aplicación ejecutable, proceso, servicio
 * desplegable o almacén de datos principal. No significa Docker Compose por sí
 * mismo, ni cualquier módulo/clase/librería interna del backend.</p>
 */
public final class C4ContainerProfessionalSemantics {

    public boolean isC4ContainerLevelNode(ArchitectureNode node) {
        if (node == null) {
            return false;
        }
        return switch (node.kind()) {
            case APPLICATION, API, DATABASE, EXTERNAL_SERVICE -> true;
            case CONTAINER -> !isDeploymentMechanism(node) && !isInternalImplementationDetail(node);
            default -> false;
        };
    }

    public boolean isDeploymentMechanism(ArchitectureNode node) {
        String text = searchable(node);
        return containsAny(text,
                "docker compose", "docker-compose", "compose", "dockerfile", "contenedor docker",
                "kubernetes", "k8s", "helm", "nginx", "reverse proxy", "proxy inverso",
                "servidor", "server", "vps", "vm", "maquina virtual", "máquina virtual",
                "puerto", "puertos", "red local", "lan", "firewall", "balanceador");
    }

    public boolean isInternalImplementationDetail(ArchitectureNode node) {
        String text = searchable(node);
        if (containsAny(text, "worker", "cola", "queue", "servicio independiente", "proceso independiente",
                "desplegable", "deployable", "microservicio", "servicio externo")) {
            return false;
        }
        return containsAny(text,
                "generador pdf", "generador de pdf", "generador de reportes", "reporte interno",
                "libreria", "librería", "biblioteca", "modulo", "módulo", "paquete", "clase",
                "jwt", "token", "password", "hash", "middleware", "filtro", "interceptor",
                "controlador", "controller", "repositorio", "repository", "servicio de dominio");
    }

    public boolean isSuspiciousContainerRelation(ArchitectureEdge edge, ArchitectureNode source, ArchitectureNode target) {
        if (edge == null) {
            return false;
        }
        return source != null && isInternalImplementationDetail(source)
                || target != null && isInternalImplementationDetail(target)
                || source != null && isDeploymentMechanism(source)
                || target != null && isDeploymentMechanism(target);
    }

    public String nodeGuidance(ArchitectureNode node) {
        if (isDeploymentMechanism(node)) {
            return "C4 Contenedores no debe modelar Docker Compose, servidores, puertos, redes o herramientas de despliegue como contenedores; muévelos a Despliegue técnico: "
                    + node.displayName();
        }
        if (isInternalImplementationDetail(node)) {
            return "C4 Contenedores debe mostrar piezas ejecutables/desplegables o almacenes principales; módulos internos, JWT, librerías o generadores embebidos van como responsabilidad/nota del backend: "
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
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        return normalized
                .replace('á', 'a')
                .replace('é', 'e')
                .replace('í', 'i')
                .replace('ó', 'o')
                .replace('ú', 'u')
                .replace('ñ', 'n');
    }
}
