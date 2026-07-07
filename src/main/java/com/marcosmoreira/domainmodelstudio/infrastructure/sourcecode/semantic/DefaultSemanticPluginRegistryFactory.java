package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRegistryMetadata;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginSignal;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginSignalKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginVersionRange;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticSupportLevel;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Construye el registro auditable de enriquecedores realmente ejecutables en esta distribución. */
public final class DefaultSemanticPluginRegistryFactory {
    public static final String REGISTRY_ID = "dms-default-semantic-plugins";
    public static final String REGISTRY_REVISION = "2026.07.05.3";

    public SemanticPluginRegistry create() {
        return new SemanticPluginRegistry(
                new SemanticPluginRegistryMetadata(1, REGISTRY_ID, REGISTRY_REVISION, "2026-07-04"),
                List.of(spring(), jpa(), lombok(), angular(), djangoOrm(), fastApiHttp()));
    }

    private SemanticPluginDescriptor spring() {
        return plugin(
                SemanticPluginIds.SPRING_CORE_WEB,
                "spring-framework",
                SourceLanguage.JAVA,
                Set.of("spring-stereotypes", "spring-web-endpoints"),
                List.of(
                        signal("spring-annotations", SemanticPluginSignalKind.ANNOTATION,
                                "Controller, RestController, Service, Repository, Component y mappings conocidos.",
                                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION), false),
                        signal("spring-web-api", SemanticPluginSignalKind.FRAMEWORK_API,
                                "Endpoints derivados de mappings Spring Web explícitos.",
                                Set.of(SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticEvidenceKind.ANNOTATION), false)),
                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION, SourceCodeSemanticEvidenceKind.FRAMEWORK_API),
                List.of(
                        "La procedencia de importación Java aún no se certifica con precisión equivalente a Angular.",
                        "El rango tecnológico no se hace cumplir todavía; la compatibilidad de versiones se evalúa por separado."),
                Map.of("implementation", "JavaSpringSemanticEnricher"));
    }

    private SemanticPluginDescriptor jpa() {
        return plugin(
                SemanticPluginIds.JPA_RELATIONS,
                "jpa",
                SourceLanguage.JAVA,
                Set.of("jpa-relations", "jpa-ownership"),
                List.of(
                        signal("jpa-annotations", SemanticPluginSignalKind.ANNOTATION,
                                "Entity, Embeddable y anotaciones relacionales JPA conocidas.",
                                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION), false),
                        signal("jpa-relation-api", SemanticPluginSignalKind.FRAMEWORK_API,
                                "Cardinalidad y ownership derivados de metadata JPA explícita.",
                                Set.of(SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticEvidenceKind.ANNOTATION), false)),
                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION, SourceCodeSemanticEvidenceKind.FRAMEWORK_API),
                List.of(
                        "Extensiones específicas de proveedores ORM no quedan certificadas por este plugin.",
                        "El rango tecnológico no se hace cumplir todavía."),
                Map.of("implementation", "JavaJpaSemanticEnricher"));
    }

    private SemanticPluginDescriptor lombok() {
        return plugin(
                SemanticPluginIds.LOMBOK_GENERATED_MEMBERS,
                "lombok",
                SourceLanguage.JAVA,
                Set.of("lombok-generated-members"),
                List.of(
                        signal("lombok-annotations", SemanticPluginSignalKind.ANNOTATION,
                                "Anotaciones Lombok conocidas con efecto estructural.",
                                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION), false),
                        signal("lombok-synthetic-members", SemanticPluginSignalKind.GENERATED_MEMBER,
                                "Constructores y factories sintéticas modeladas sin ejecutar annotation processors.",
                                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION), false)),
                Set.of(SourceCodeSemanticEvidenceKind.ANNOTATION),
                List.of(
                        "No se ejecuta el annotation processor de Lombok.",
                        "Solo se materializan patrones generados explícitamente certificados."),
                Map.of("implementation", "JavaLombokSemanticEnricher"));
    }

    private SemanticPluginDescriptor angular() {
        return plugin(
                SemanticPluginIds.ANGULAR_CORE,
                "angular-core",
                SourceLanguage.TYPESCRIPT,
                Set.of("angular-core-decorators", "angular-constructor-di"),
                List.of(
                        signal("angular-core-import-provenance", SemanticPluginSignalKind.IMPORT_PROVENANCE,
                                "Símbolos resueltos desde @angular/core, incluidos aliases y namespace imports.",
                                Set.of(SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY), true),
                        signal("angular-core-decorators", SemanticPluginSignalKind.DECORATOR,
                                "Component, Injectable, Directive, Pipe y NgModule con procedencia demostrable.",
                                Set.of(SourceCodeSemanticEvidenceKind.DECORATOR, SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY), true)),
                Set.of(SourceCodeSemanticEvidenceKind.DECORATOR, SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY,
                        SourceCodeSemanticEvidenceKind.CONSTRUCTOR_PARAMETER),
                List.of(
                        "NgRx y librerías Angular externas no se interpretan automáticamente.",
                        "Tokens DI sin tipo no inventan clases."),
                Map.of("implementation", "TypeScriptAngularSemanticEnricher"));
    }

    private SemanticPluginDescriptor fastApiHttp() {
        return plugin(
                SemanticPluginIds.FASTAPI_HTTP,
                "fastapi",
                SourceLanguage.PYTHON,
                Set.of("fastapi-http-endpoints", "fastapi-router-prefixes", "cross-stack-http-evidence"),
                List.of(
                        signal("fastapi-import-provenance", SemanticPluginSignalKind.IMPORT_PROVENANCE,
                                "FastAPI y APIRouter resueltos desde imports reales, incluidos aliases.",
                                Set.of(SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY), true),
                        signal("fastapi-constructor-provenance", SemanticPluginSignalKind.FRAMEWORK_API,
                                "Instancias FastAPI/APIRouter demostradas mediante llamadas constructoras AST.",
                                Set.of(SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticEvidenceKind.LANGUAGE_AST), true),
                        signal("fastapi-route-decorators", SemanticPluginSignalKind.DECORATOR,
                                "Endpoints HTTP derivados de decoradores get/post/put/delete/patch/options/head/api_route.",
                                Set.of(SourceCodeSemanticEvidenceKind.DECORATOR, SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY,
                                        SourceCodeSemanticEvidenceKind.FRAMEWORK_API), true)),
                Set.of(SourceCodeSemanticEvidenceKind.LANGUAGE_AST, SourceCodeSemanticEvidenceKind.DECORATOR,
                        SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY),
                List.of(
                        "include_router con prefijo externo no se ejecuta; se certifican prefijos declarados en APIRouter.",
                        "Dependencias y decorators dinámicos no inventan endpoints."),
                Map.of("implementation", "PythonFastApiHttpSemanticEnricher"));
    }

    private SemanticPluginDescriptor djangoOrm() {
        return plugin(
                SemanticPluginIds.DJANGO_ORM,
                "django-orm",
                SourceLanguage.PYTHON,
                Set.of("django-model-types", "django-relational-fields", "django-field-metadata", "django-model-meta"),
                List.of(
                        signal("django-import-provenance", SemanticPluginSignalKind.IMPORT_PROVENANCE,
                                "Procedencia demostrable desde django.db.models.",
                                Set.of(SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY), true),
                        signal("django-model-hierarchy", SemanticPluginSignalKind.TYPE_HIERARCHY,
                                "Herencia explícita de django.db.models.Model o de modelos ya demostrados.",
                                Set.of(SourceCodeSemanticEvidenceKind.LANGUAGE_AST, SourceCodeSemanticEvidenceKind.FRAMEWORK_API), true),
                        signal("django-field-api", SemanticPluginSignalKind.FRAMEWORK_API,
                                "Campos ORM y relaciones declarados mediante APIs de django.db.models.",
                                Set.of(SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY), true)),
                Set.of(SourceCodeSemanticEvidenceKind.LANGUAGE_AST, SourceCodeSemanticEvidenceKind.FRAMEWORK_API,
                        SourceCodeSemanticEvidenceKind.IMPORT_OR_DEPENDENCY),
                List.of(
                        "Managers, metaclases, campos de terceros y relaciones genéricas quedan fuera del alcance certificado.",
                        "No se ejecutan imports ni descriptores del proyecto."),
                Map.of("implementation", "PythonDjangoOrmSemanticEnricher"));
    }

    private SemanticPluginDescriptor plugin(
            String pluginId,
            String technologyId,
            SourceLanguage language,
            Set<String> capabilityIds,
            List<SemanticPluginSignal> signals,
            Set<SourceCodeSemanticEvidenceKind> evidence,
            List<String> degradations,
            Map<String, String> metadata
    ) {
        return new SemanticPluginDescriptor(
                pluginId,
                SemanticPluginIds.VERSION_1,
                technologyId,
                language,
                SemanticPluginVersionRange.unboundedUnverified(
                        "Compatibilidad de versiones separada del registro de ejecución; rango aún no aplicado por el plugin."),
                SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED,
                capabilityIds,
                signals,
                evidence,
                degradations,
                metadata);
    }

    private SemanticPluginSignal signal(
            String id,
            SemanticPluginSignalKind kind,
            String description,
            Set<SourceCodeSemanticEvidenceKind> evidence,
            boolean provenanceRequired
    ) {
        return new SemanticPluginSignal(id, kind, description, evidence, provenanceRequired);
    }
}
