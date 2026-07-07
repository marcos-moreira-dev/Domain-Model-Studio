package com.marcosmoreira.domainmodelstudio.infrastructure.resources;

import com.marcosmoreira.domainmodelstudio.application.catalog.DiagramTypeOfficialDefinition;
import com.marcosmoreira.domainmodelstudio.application.resources.AiResourceDescriptor;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCapability;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Auditoría viva para que catálogo, gramáticas, ejemplos y recursos IA no se desalineen.
 *
 * <p>Esta clase no interpreta Markdown ni reemplaza los parsers. Verifica el contrato de
 * producto: lo que el catálogo promete debe existir como descriptor exportable y los
 * ejemplos mencionados por el catálogo deben estar registrados en Recursos IA.
 * Normalmente se ejecuta con {@code DefaultDiagramTypeDefinitions.all()} y
 * {@code OfficialAiResourceDescriptors.all()}.</p>
 */
public final class AiResourceLivingDocumentationAuditService {

    public List<AiResourceLivingDocumentationIssue> audit(
            List<DiagramTypeOfficialDefinition> definitions,
            List<AiResourceDescriptor> resources
    ) {
        Objects.requireNonNull(definitions, "definitions");
        Objects.requireNonNull(resources, "resources");
        List<AiResourceLivingDocumentationIssue> issues = new ArrayList<>();
        requireUniqueResourceIds(resources, issues);
        requireUniqueExportableFileNames(resources, issues);
        requireCatalogReferences(definitions, resources, issues);
        requireImportableResourcesUseImportableKinds(resources, issues);
        return List.copyOf(issues);
    }

    private static void requireUniqueResourceIds(
            List<AiResourceDescriptor> resources,
            List<AiResourceLivingDocumentationIssue> issues
    ) {
        Set<String> seen = new HashSet<>();
        for (AiResourceDescriptor resource : resources) {
            if (!seen.add(resource.id())) {
                issues.add(new AiResourceLivingDocumentationIssue(
                        "RIA-001",
                        resource.id(),
                        "ID de recurso IA duplicado."));
            }
        }
    }

    private static void requireUniqueExportableFileNames(
            List<AiResourceDescriptor> resources,
            List<AiResourceLivingDocumentationIssue> issues
    ) {
        Set<String> seen = new HashSet<>();
        for (AiResourceDescriptor resource : resources) {
            if (!resource.exportable()) {
                continue;
            }
            if (!seen.add(resource.fileName())) {
                issues.add(new AiResourceLivingDocumentationIssue(
                        "RIA-002",
                        resource.fileName(),
                        "Archivo exportable duplicado; usar alias no exportable cuando comparta archivo."));
            }
        }
    }

    private static void requireCatalogReferences(
            List<DiagramTypeOfficialDefinition> definitions,
            List<AiResourceDescriptor> resources,
            List<AiResourceLivingDocumentationIssue> issues
    ) {
        Map<String, AiResourceDescriptor> byId = resources.stream()
                .collect(Collectors.toMap(AiResourceDescriptor::id, resource -> resource, (left, right) -> left));
        Map<String, AiResourceDescriptor> byFileName = resources.stream()
                .filter(AiResourceDescriptor::exportable)
                .collect(Collectors.toMap(AiResourceDescriptor::fileName, resource -> resource, (left, right) -> left));

        for (DiagramTypeOfficialDefinition definition : definitions) {
            boolean expectsAiResources = definition.capabilities().has(DiagramCapability.AI_RESOURCES)
                    || definition.capabilities().has(DiagramCapability.IMPORT_MARKDOWN);
            if (expectsAiResources && definition.grammarResourceId().isBlank()) {
                issues.add(new AiResourceLivingDocumentationIssue(
                        "RIA-010",
                        definition.id().value(),
                        "El tipo promete Recursos IA o importación Markdown, pero no declara gramática oficial."));
            }
            if (!definition.grammarResourceId().isBlank() && !byId.containsKey(definition.grammarResourceId())) {
                issues.add(new AiResourceLivingDocumentationIssue(
                        "RIA-011",
                        definition.id().value(),
                        "La gramática declarada no existe en OfficialAiResourceDescriptors: "
                                + definition.grammarResourceId()));
            }
            requireRegisteredResource(definition.id().value(), "RIA-012", definition.minimalExampleResource(), byFileName, issues);
            requireRegisteredResource(definition.id().value(), "RIA-013", definition.officialExampleResource(), byFileName, issues);
        }
    }

    private static void requireRegisteredResource(
            String diagramType,
            String code,
            String classpathResource,
            Map<String, AiResourceDescriptor> byFileName,
            List<AiResourceLivingDocumentationIssue> issues
    ) {
        if (classpathResource == null || classpathResource.isBlank()) {
            return;
        }
        String fileName = stripAiResourcePrefix(classpathResource);
        if (!byFileName.containsKey(fileName)) {
            issues.add(new AiResourceLivingDocumentationIssue(
                    code,
                    diagramType,
                    "El catálogo referencia un ejemplo que no está registrado como recurso IA exportable: "
                            + classpathResource));
        }
    }

    private static void requireImportableResourcesUseImportableKinds(
            List<AiResourceDescriptor> resources,
            List<AiResourceLivingDocumentationIssue> issues
    ) {
        Map<String, List<AiResourceDescriptor>> importableByType = new HashMap<>();
        for (AiResourceDescriptor resource : resources) {
            if (!resource.importableByApplication()) {
                continue;
            }
            AiResourceKind kind = AiResourceProductizationPolicy.kindOf(resource);
            if (kind == AiResourceKind.PROMPT_GUIDE || kind == AiResourceKind.REFERENCE) {
                issues.add(new AiResourceLivingDocumentationIssue(
                        "RIA-020",
                        resource.id(),
                        "Un prompt o referencia no debe marcarse como importable por la aplicación."));
            }
            importableByType.computeIfAbsent(resource.diagramTypeId().value(), ignored -> new ArrayList<>()).add(resource);
        }
        for (Map.Entry<String, List<AiResourceDescriptor>> entry : importableByType.entrySet()) {
            boolean hasExample = entry.getValue().stream()
                    .map(AiResourceProductizationPolicy::kindOf)
                    .anyMatch(kind -> kind == AiResourceKind.MINIMAL_EXAMPLE || kind == AiResourceKind.FULL_EXAMPLE);
            if (!hasExample) {
                issues.add(new AiResourceLivingDocumentationIssue(
                        "RIA-021",
                        entry.getKey(),
                        "El tipo tiene recursos importables, pero ningún ejemplo mínimo/completo registrado para smoke de IA."));
            }
        }
    }

    private static String stripAiResourcePrefix(String classpathResource) {
        String cleaned = classpathResource.strip();
        return cleaned.startsWith("ai-resources/") ? cleaned.substring("ai-resources/".length()) : cleaned;
    }
}
