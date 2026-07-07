package com.marcosmoreira.domainmodelstudio.application.architecture;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNode;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNodeKind;
import org.junit.jupiter.api.Test;

class C4ContainerProfessionalSemanticsTest {

    private final C4ContainerProfessionalSemantics semantics = new C4ContainerProfessionalSemantics();

    @Test
    void acceptsRealApplicationsApisDataStoresAndDeployableWorkers() {
        assertAll(
                () -> assertTrue(semantics.isC4ContainerLevelNode(node("desktop", ArchitectureNodeKind.APPLICATION, "Aplicación desktop JavaFX"))),
                () -> assertTrue(semantics.isC4ContainerLevelNode(node("api", ArchitectureNodeKind.API, "API backend Spring Boot"))),
                () -> assertTrue(semantics.isC4ContainerLevelNode(node("db", ArchitectureNodeKind.DATABASE, "Base de datos PostgreSQL"))),
                () -> assertTrue(semantics.isC4ContainerLevelNode(node("worker", ArchitectureNodeKind.CONTAINER, "Cola/worker de reportes", "proceso desplegable independiente")))
        );
    }

    @Test
    void rejectsDeploymentMechanismsAndInternalImplementationDetails() {
        ArchitectureNode dockerCompose = node("compose", ArchitectureNodeKind.CONTAINER, "Docker Compose", "levanta backend y PostgreSQL");
        ArchitectureNode jwt = node("jwt", ArchitectureNodeKind.CONTAINER, "Seguridad JWT", "emisión y validación de tokens");
        ArchitectureNode pdf = node("pdf", ArchitectureNodeKind.CONTAINER, "Generador PDF", "librería interna del backend");

        assertAll(
                () -> assertTrue(semantics.isDeploymentMechanism(dockerCompose)),
                () -> assertFalse(semantics.isC4ContainerLevelNode(dockerCompose)),
                () -> assertTrue(semantics.isInternalImplementationDetail(jwt)),
                () -> assertFalse(semantics.isC4ContainerLevelNode(jwt)),
                () -> assertTrue(semantics.isInternalImplementationDetail(pdf)),
                () -> assertFalse(semantics.isC4ContainerLevelNode(pdf))
        );
    }

    private static ArchitectureNode node(String id, ArchitectureNodeKind kind, String name) {
        return node(id, kind, name, "");
    }

    private static ArchitectureNode node(String id, ArchitectureNodeKind kind, String name, String description) {
        return new ArchitectureNode(id, kind, name, "", "", "", description, "", 0);
    }
}
