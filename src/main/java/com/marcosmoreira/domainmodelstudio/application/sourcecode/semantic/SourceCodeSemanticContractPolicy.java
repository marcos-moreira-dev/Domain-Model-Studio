package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.List;
import java.util.Locale;

/** Reglas transversales: lenguaje primero, framework después y nombres como evidencia débil. */
public final class SourceCodeSemanticContractPolicy {

    private SourceCodeSemanticContractPolicy() {
    }

    public static SourceCodeSemanticAssertion assertionFromEvidence(List<SourceCodeSemanticEvidence> evidence) {
        List<SourceCodeSemanticEvidence> safeEvidence = evidence == null ? List.of() : evidence;
        if (safeEvidence.stream().anyMatch(SourceCodeSemanticContractPolicy::isExplicitStructuralEvidence)) {
            return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.CONFIRMED, null,
                    "Relación confirmada por evidencia estructural explícita.", safeEvidence, java.util.Map.of());
        }
        if (safeEvidence.stream().anyMatch(SourceCodeSemanticContractPolicy::isNamingOrFolderEvidence)) {
            return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.CANDIDATE, SourceCodeSemanticConfidence.LOW,
                    "Señal basada en convención; no debe mostrarse como relación UML normal por defecto.", safeEvidence, java.util.Map.of());
        }
        if (safeEvidence.isEmpty()) {
            return SourceCodeSemanticAssertion.unresolved("No hay evidencia suficiente para afirmar una relación estructural.");
        }
        return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.UNRESOLVED, null,
                "La evidencia existe, pero no alcanza el umbral transversal de confirmación.", safeEvidence, java.util.Map.of());
    }

    public static SourceCodeSemanticAssertion fieldTypeAssertion(String memberName, String typeName) {
        return SourceCodeSemanticAssertion.confirmed("Campo tipado explícito en el lenguaje.",
                new SourceCodeSemanticEvidence(SourceCodeSemanticEvidenceKind.FIELD_TYPE,
                        "El miembro '" + normalize(memberName) + "' declara tipo '" + normalize(typeName) + "'.",
                        normalize(typeName), null, SourceCodeSemanticConfidence.HIGH, java.util.Map.of()));
    }

    public static SourceCodeSemanticAssertion namingConventionAssertion(String reason) {
        return SourceCodeSemanticAssertion.candidate("Convención nominal no confirmada por referencia estructural.",
                new SourceCodeSemanticEvidence(SourceCodeSemanticEvidenceKind.NAMING_CONVENTION,
                        reason, "", null, SourceCodeSemanticConfidence.LOW, java.util.Map.of()));
    }

    public static SourceCodeSemanticTechnologySupport supportForDetectedTechnology(String technologyId,
                                                                                   boolean structuralPluginAvailable,
                                                                                   boolean knownNoClassImpact) {
        String normalized = normalize(technologyId).toLowerCase(Locale.ROOT);
        if (structuralPluginAvailable) {
            return new SourceCodeSemanticTechnologySupport(normalized, normalized,
                    SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED,
                    "DMS puede enriquecer estructura de clases con reglas certificadas para esta tecnología.",
                    "", java.util.Map.of());
        }
        if (knownNoClassImpact) {
            return new SourceCodeSemanticTechnologySupport(normalized, normalized,
                    SourceCodeSemanticSupportLevel.STRUCTURAL_IMPACT_NOT_EXPECTED,
                    "Tecnología detectada; no se espera impacto estructural directo en diagramas de clases.",
                    "", java.util.Map.of());
        }
        return new SourceCodeSemanticTechnologySupport(normalized, normalized,
                SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY,
                "DMS continuará con semántica estándar del lenguaje.",
                "Estructuras expresadas exclusivamente mediante APIs propias de esta dependencia podrían omitirse o interpretarse de forma conservadora.",
                java.util.Map.of());
    }

    private static boolean isExplicitStructuralEvidence(SourceCodeSemanticEvidence evidence) {
        return switch (evidence.kind()) {
            case LANGUAGE_AST, TYPE_DECLARATION, FIELD_TYPE, CONSTRUCTOR_PARAMETER, METHOD_SIGNATURE,
                    ANNOTATION, DECORATOR, FRAMEWORK_API -> evidence.confidence().isAtLeast(SourceCodeSemanticConfidence.MEDIUM);
            default -> false;
        };
    }

    private static boolean isNamingOrFolderEvidence(SourceCodeSemanticEvidence evidence) {
        return evidence.kind() == SourceCodeSemanticEvidenceKind.NAMING_CONVENTION
                || evidence.kind() == SourceCodeSemanticEvidenceKind.FOLDER_CONVENTION;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
