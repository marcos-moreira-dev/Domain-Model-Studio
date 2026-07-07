package com.marcosmoreira.domainmodelstudio.application.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdge;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNode;
import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureNodeKind;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArchitectureDiagramValidationPolicyTest {

    private final ValidateArchitectureDiagramUseCase validator = new ValidateArchitectureDiagramUseCase();

    @Test
    void c4ContextWarnsWhenItDropsToContainersLevel() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.C4_CONTEXT,
                List.of(
                        node("sys", ArchitectureNodeKind.SOFTWARE_SYSTEM),
                        node("api", ArchitectureNodeKind.API)
                ), List.of(), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("no debería bajar al nivel")),
                "C4 contexto debe proteger el nivel de abstracción");
    }

    @Test
    void c4ContainersWarnsWhenItUsesDeploymentNodes() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.C4_CONTAINERS,
                List.of(
                        node("backend", ArchitectureNodeKind.API),
                        node("server", ArchitectureNodeKind.SERVER)
                ), List.of(), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("detalles físicos de despliegue")),
                "C4 contenedores no debe confundirse con despliegue técnico");
    }

    @Test
    void c4ContainersWarnsAboutDockerComposeAndInternalPdfGenerators() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.C4_CONTAINERS,
                List.of(
                        node("desktop", ArchitectureNodeKind.APPLICATION),
                        node("api", ArchitectureNodeKind.API),
                        node("db", ArchitectureNodeKind.DATABASE),
                        namedNode("compose", ArchitectureNodeKind.ARTIFACT, "Docker Compose"),
                        namedNode("pdf", ArchitectureNodeKind.CONTAINER, "Generador PDF")
                ),
                List.of(new ArchitectureEdge("edge-pdf", "api", "pdf", ArchitectureEdgeKind.CALLS, "pide PDF", "", "")), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("Docker Compose")),
                "Docker Compose debe salir de C4 Contenedores y pasar a despliegue técnico");
        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("generadores embebidos") || text.contains("Generador PDF")),
                "Un generador PDF embebido no debe modelarse como contenedor C4 independiente");
        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("Relación C4 Contenedores")),
                "Las relaciones hacia detalles internos también deben quedar marcadas");
    }

    @Test
    void deploymentWarnsAboutUnlabeledTechnicalConnection() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.TECHNICAL_DEPLOYMENT,
                List.of(
                        node("prod", ArchitectureNodeKind.ENVIRONMENT),
                        node("service", ArchitectureNodeKind.SERVICE)
                ),
                List.of(new ArchitectureEdge("edge-1", "service", "prod", ArchitectureEdgeKind.DEPLOYS_TO, "", "", "")), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("protocolo, puerto o intención")),
                "despliegue debe pedir etiquetas técnicas cuando la conexión no explica nada");
    }


    @Test
    void deploymentWarnsWhenEnvironmentsAreConnectedAsNestedZones() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.TECHNICAL_DEPLOYMENT,
                List.of(
                        namedNode("dev", ArchitectureNodeKind.ENVIRONMENT, "Desarrollo local"),
                        namedNode("prod", ArchitectureNodeKind.ENVIRONMENT, "Producción local")
                ),
                List.of(new ArchitectureEdge("edge-env", "dev", "prod", ArchitectureEdgeKind.CONNECTS_TO, "contiene", "", "")), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("no debe anidar ambientes")),
                "los ambientes deben quedar separados, no enlazados como jerarquía falsa");
    }

    @Test
    void deploymentWarnsAboutSecretsOrOperationalRulesAsNodes() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.TECHNICAL_DEPLOYMENT,
                List.of(
                        node("prod", ArchitectureNodeKind.ENVIRONMENT),
                        node("server", ArchitectureNodeKind.SERVER),
                        namedNode("env", ArchitectureNodeKind.ARTIFACT, "Credenciales .env fuera del repositorio")
                ), List.of(), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("credenciales") || text.contains("secretos")),
                "credenciales y reglas de operación deben quedar como notas, no como nodos de despliegue");
    }

    @Test
    void deploymentWarnsAboutSuspiciousHostingDirection() {
        ArchitectureDiagramDocument document = new ArchitectureDiagramDocument(
                "Sistema", "borrador", LocalDate.now(), ArchitectureDiagramKind.TECHNICAL_DEPLOYMENT,
                List.of(
                        namedNode("api", ArchitectureNodeKind.SERVICE, "Servicio web"),
                        namedNode("server", ArchitectureNodeKind.SERVER, "Servidor piloto")
                ),
                List.of(new ArchitectureEdge("edge-host", "api", "server", ArchitectureEdgeKind.HOSTS, "aloja", "", "")), "");

        var result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(text -> text.contains("Aloja") && text.contains("sospechosa")),
                "un servicio no debería alojar al servidor; normalmente el servidor aloja el servicio");
    }

    private static ArchitectureNode node(String id, ArchitectureNodeKind kind) {
        return new ArchitectureNode(id, kind, kind.displayName(), "", "", "", "", "", 0);
    }

    private static ArchitectureNode namedNode(String id, ArchitectureNodeKind kind, String name) {
        return new ArchitectureNode(id, kind, name, "", "", "", "", "", 0);
    }
}
