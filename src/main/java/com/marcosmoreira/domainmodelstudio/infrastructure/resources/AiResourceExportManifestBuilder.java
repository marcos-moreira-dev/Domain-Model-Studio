package com.marcosmoreira.domainmodelstudio.infrastructure.resources;

import com.marcosmoreira.domainmodelstudio.application.resources.AiResourceDescriptor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Construye los manifiestos editoriales exportados junto con los recursos IA. */
final class AiResourceExportManifestBuilder {

    private AiResourceExportManifestBuilder() {
    }

    static String buildIndex(List<AiResourceDescriptor> resources) {
        List<AiResourceDescriptor> safeResources = List.copyOf(Objects.requireNonNull(resources, "resources"));
        StringBuilder builder = new StringBuilder();
        builder.append("# Recursos IA de Domain Model Studio\n\n");
        builder.append("Paquete productizado de gramáticas, plantillas y ejemplos Markdown para trabajar con IA. ");
        builder.append("Cada entrada declara su tipo de recurso, uso recomendado y contrato de importación.\n\n");
        builder.append("## Contrato del paquete\n\n");
        builder.append("- Una plantilla IA puede requerir completar campos antes de importarse.\n");
        builder.append("- Un ejemplo oficial importable debe abrirse con el `diagram_type` indicado.\n");
        builder.append("- El levantamiento lógico es fuente lógica canónica; cualquier uso posterior produce borradores revisables bajo revisión humana.\n");
        builder.append("- No asumir importabilidad si este índice dice `no`.\n");
        builder.append("- Revisar `01_mapa_vivo_recursos_ia.md` antes de pedirle a una IA que genere Markdown para un tipo concreto.\n\n");
        for (Map.Entry<AiResourceKind, List<AiResourceDescriptor>> entry : groupByKind(safeResources).entrySet()) {
            builder.append("## ").append(entry.getKey().displayName()).append("\n\n");
            for (AiResourceDescriptor resource : entry.getValue()) {
                appendResource(builder, resource);
            }
        }
        return builder.toString();
    }

    static String buildLivingMap(List<AiResourceDescriptor> resources) {
        List<AiResourceDescriptor> safeResources = List.copyOf(Objects.requireNonNull(resources, "resources"));
        StringBuilder builder = new StringBuilder();
        builder.append("# Mapa vivo de gramáticas, recursos IA y ejemplos\n\n");
        builder.append("Este archivo se genera al exportar recursos IA. Sirve como contrato operativo para decidir qué copiar a una IA, qué importar en Domain Model Studio y qué revisar manualmente.\n\n");
        builder.append("## Reglas de uso\n\n");
        builder.append("1. Primero leer la gramática del tipo de diagrama.\n");
        builder.append("2. Luego usar una plantilla o ejemplo del mismo `diagram_type`.\n");
        builder.append("3. Pedir Markdown importable, no una explicación libre.\n");
        builder.append("4. Importar solo archivos marcados como importables por la aplicación.\n");
        builder.append("5. Revisar visualmente y guardar `.dms` antes de tratarlo como entregable.\n\n");
        builder.append("## Por tipo de diagrama\n\n");
        for (Map.Entry<String, List<AiResourceDescriptor>> entry : groupByDiagramType(safeResources).entrySet()) {
            builder.append("### `").append(entry.getKey()).append("`\n\n");
            List<AiResourceDescriptor> ordered = entry.getValue().stream()
                    .sorted(Comparator
                            .comparing((AiResourceDescriptor resource) -> AiResourceProductizationPolicy.kindOf(resource).ordinal())
                            .thenComparing(AiResourceDescriptor::fileName))
                    .toList();
            for (AiResourceDescriptor resource : ordered) {
                builder.append("- `").append(resource.fileName()).append("` — ");
                builder.append(AiResourceProductizationPolicy.kindOf(resource).displayName()).append("; ");
                builder.append(resource.importableByApplication() ? "importable" : "no importable").append(". ");
                builder.append(AiResourceProductizationPolicy.importContract(resource)).append("\n");
            }
            builder.append("\n");
        }
        builder.append("## Señales de alerta\n\n");
        builder.append("- No importar prompts, índices ni documentos de contrato como proyectos.\n");
        builder.append("- No mezclar `diagram_type` entre una gramática y una plantilla de otra familia.\n");
        builder.append("- No tratar Docker Compose como contenedor C4 ni notas operativas como nodos de despliegue.\n");
        builder.append("- En UML Secuencia, usar participantes, mensajes y fragmentos combinados; no convertir alternativas en lifelines.\n");
        builder.append("- En UML Casos de uso, mantener actores fuera del límite del sistema.\n");
        return builder.toString();
    }

    private static Map<AiResourceKind, List<AiResourceDescriptor>> groupByKind(List<AiResourceDescriptor> resources) {
        Map<AiResourceKind, List<AiResourceDescriptor>> grouped = new LinkedHashMap<>();
        for (AiResourceKind kind : AiResourceKind.values()) {
            grouped.put(kind, new ArrayList<>());
        }
        for (AiResourceDescriptor resource : resources) {
            grouped.get(AiResourceProductizationPolicy.kindOf(resource)).add(resource);
        }
        grouped.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        return grouped;
    }

    private static Map<String, List<AiResourceDescriptor>> groupByDiagramType(List<AiResourceDescriptor> resources) {
        Map<String, List<AiResourceDescriptor>> grouped = new LinkedHashMap<>();
        resources.stream()
                .sorted(Comparator.comparing(resource -> resource.diagramTypeId().value()))
                .forEach(resource -> grouped
                        .computeIfAbsent(resource.diagramTypeId().value(), ignored -> new ArrayList<>())
                        .add(resource));
        return grouped;
    }

    private static void appendResource(StringBuilder builder, AiResourceDescriptor resource) {
        builder.append("- `").append(resource.fileName()).append("` — ").append(resource.description()).append("\n");
        builder.append("  - Recurso: `").append(resource.id()).append("`\n");
        builder.append("  - Tipo de diagrama: `").append(resource.diagramTypeId().value()).append("`\n");
        builder.append("  - Tipo de recurso: ").append(AiResourceProductizationPolicy.kindOf(resource).displayName()).append("\n");
        builder.append("  - Uso recomendado: ").append(AiResourceProductizationPolicy.recommendedUse(resource)).append("\n");
        builder.append("  - Importable por la aplicación: ").append(resource.importableByApplication() ? "sí" : "no").append("\n");
        builder.append("  - Contrato de importación: ").append(AiResourceProductizationPolicy.importContract(resource)).append("\n");
    }
}
