package com.marcosmoreira.domainmodelstudio.application.architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdge;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNode;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNodeKind;
import org.junit.jupiter.api.Test;

class TechnicalDeploymentProfessionalSemanticsTest {

    private final TechnicalDeploymentProfessionalSemantics semantics = new TechnicalDeploymentProfessionalSemantics();

    @Test
    void acceptsRuntimeDeploymentNodes() {
        assertTrue(semantics.isDeploymentRuntimeNode(node("prod", ArchitectureNodeKind.ENVIRONMENT, "Producción")));
        assertTrue(semantics.isDeploymentRuntimeNode(node("server", ArchitectureNodeKind.SERVER, "Servidor")));
        assertTrue(semantics.isDeploymentRuntimeNode(node("api", ArchitectureNodeKind.SERVICE, "Servicio API")));
        assertTrue(semantics.isDeploymentRuntimeNode(node("db", ArchitectureNodeKind.DATABASE, "Base PostgreSQL")));
    }

    @Test
    void detectsC4AbstractionsThatDoNotBelongToDeployment() {
        assertTrue(semantics.isC4Abstraction(node("system", ArchitectureNodeKind.SOFTWARE_SYSTEM, "Sistema administrativo")));
        assertTrue(semantics.isC4Abstraction(node("api", ArchitectureNodeKind.API, "API backend C4")));
        assertFalse(semantics.isC4Abstraction(node("service", ArchitectureNodeKind.SERVICE, "Servicio backend desplegado")));
    }

    @Test
    void detectsOperationalNotesDisguisedAsNodes() {
        assertTrue(semantics.looksLikeOperationalNote(node("secret", ArchitectureNodeKind.ARTIFACT, "Credenciales .env fuera del repositorio")));
        assertTrue(semantics.looksLikeOperationalNote(node("tests", ArchitectureNodeKind.SERVICE, "Testcontainers usa PostgreSQL temporal")));
        assertFalse(semantics.looksLikeOperationalNote(node("api", ArchitectureNodeKind.SERVICE, "API backend Spring Boot")));
    }

    @Test
    void detectsSuspiciousHostingDirections() {
        ArchitectureNode service = node("service", ArchitectureNodeKind.SERVICE, "Servicio web");
        ArchitectureNode server = node("server", ArchitectureNodeKind.SERVER, "Servidor piloto");

        assertTrue(semantics.isHostDirectionSuspicious(
                new ArchitectureEdge("e1", "service", "server", ArchitectureEdgeKind.HOSTS, "aloja", "", ""),
                service,
                server));
        assertFalse(semantics.isHostDirectionSuspicious(
                new ArchitectureEdge("e2", "server", "service", ArchitectureEdgeKind.HOSTS, "aloja", "", ""),
                server,
                service));
    }

    private static ArchitectureNode node(String id, ArchitectureNodeKind kind, String name) {
        return new ArchitectureNode(id, kind, name, "", "", "", "", "", 0);
    }
}
