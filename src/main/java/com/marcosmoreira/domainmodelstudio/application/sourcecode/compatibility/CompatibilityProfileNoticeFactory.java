package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Traduce evaluación técnica a avisos que siempre incluyen una acción concreta. */
public final class CompatibilityProfileNoticeFactory {

    public List<CompatibilityProfileNotice> create(
            List<SourceCompatibilityProfileReview> reviews,
            CompatibilityCatalogLoadResult catalogLoad,
            List<String> detectionWarnings
    ) {
        Map<String, CompatibilityProfileNotice> notices = new LinkedHashMap<>();
        for (SourceCompatibilityProfileReview review : reviews == null
                ? List.<SourceCompatibilityProfileReview>of()
                : reviews) {
            addProfileNotices(notices, review);
        }
        addCatalogNotices(notices, catalogLoad);
        addDetectionNotices(notices, detectionWarnings);
        return List.copyOf(notices.values());
    }

    private void addProfileNotices(
            Map<String, CompatibilityProfileNotice> notices,
            SourceCompatibilityProfileReview review
    ) {
        SourceCompatibilityProfile profile = review.profile();
        if (profile.primaryLanguageSelection().isPresent()
                && profile.effectiveLanguageVersion().map(version -> version.versionHint().isBlank()).orElse(true)) {
            put(notices, new CompatibilityProfileNotice(
                    "missing-language-version:" + profile.sourceRootId(),
                    CompatibilityProfileNoticeSeverity.AMBIGUOUS,
                    profile.sourceRootId(),
                    "No se pudo fijar una versión efectiva para " + profile.sourceLanguage().displayName()
                            + " en " + displayRoot(profile) + ".",
                    "Revisa la evidencia del perfil o define un override de versión para este source root.",
                    ""
            ));
        }

        for (CompatibilityFinding finding : review.assessment().findings()) {
            if (finding.status() == CompatibilityStatus.INCOMPATIBLE) {
                put(notices, new CompatibilityProfileNotice(
                        "incompatible:" + profile.sourceRootId() + ":" + finding.ruleId(),
                        CompatibilityProfileNoticeSeverity.INCOMPATIBLE,
                        profile.sourceRootId(),
                        finding.message(),
                        incompatibleAction(finding),
                        finding.reference()
                ));
            } else if (finding.status() == CompatibilityStatus.UNKNOWN) {
                put(notices, new CompatibilityProfileNotice(
                        "unknown:" + profile.sourceRootId() + ":" + finding.subjectTechnologyId()
                                + ":" + finding.requiredTechnologyId(),
                        CompatibilityProfileNoticeSeverity.AMBIGUOUS,
                        profile.sourceRootId(),
                        finding.message(),
                        "Revisa las versiones detectadas y fija un override solo donde la evidencia no sea suficiente.",
                        finding.reference()
                ));
            }
        }
    }

    private void addCatalogNotices(
            Map<String, CompatibilityProfileNotice> notices,
            CompatibilityCatalogLoadResult load
    ) {
        if (load == null) {
            return;
        }
        if (load.source() == CompatibilityCatalogLoadSource.BACKUP_RECOVERY) {
            put(notices, new CompatibilityProfileNotice(
                    "catalog-backup-recovery",
                    CompatibilityProfileNoticeSeverity.RECOVERY,
                    "",
                    "El catálogo activo no pudo usarse y DMS recuperó la copia de respaldo.",
                    "Revisa o reemplaza el catálogo activo antes de actualizar reglas de compatibilidad.",
                    ""
            ));
        }
        for (String warning : load.warnings()) {
            String normalized = normalize(warning);
            if (!normalized.isBlank()) {
                put(notices, new CompatibilityProfileNotice(
                        "catalog-warning:" + Integer.toUnsignedString(normalized.hashCode()),
                        CompatibilityProfileNoticeSeverity.RECOVERY,
                        "",
                        normalized,
                        "Revisa el archivo persistido del catálogo; DMS mantuvo un fallback seguro.",
                        ""
                ));
            }
        }
    }

    private void addDetectionNotices(
            Map<String, CompatibilityProfileNotice> notices,
            List<String> warnings
    ) {
        for (String warning : warnings == null ? List.<String>of() : warnings) {
            String normalized = normalize(warning);
            if (normalized.isBlank()) {
                continue;
            }
            if (normalized.startsWith("Override no aplicado:")) {
                put(notices, new CompatibilityProfileNotice(
                        "orphan-override:" + Integer.toUnsignedString(normalized.hashCode()),
                        CompatibilityProfileNoticeSeverity.AMBIGUOUS,
                        "",
                        normalized,
                        "Elimina el override obsoleto o aplícalo a un source root y tecnología que existan.",
                        ""
                ));
            } else if (normalized.toLowerCase().contains("no se pudo autodetectar")) {
                put(notices, new CompatibilityProfileNotice(
                        "detection-degraded:" + Integer.toUnsignedString(normalized.hashCode()),
                        CompatibilityProfileNoticeSeverity.DEGRADED,
                        "",
                        normalized,
                        "Revisa los descriptores del proyecto o define overrides para las versiones críticas.",
                        ""
                ));
            }
        }
    }

    private static String incompatibleAction(CompatibilityFinding finding) {
        if (!finding.requiredTechnologyId().isBlank()) {
            return "Ajusta el override de " + finding.requiredTechnologyId()
                    + " o usa una combinación incluida en el rango esperado antes de importar.";
        }
        return "Revisa la combinación de versiones y ajusta el override del perfil antes de importar.";
    }

    private static void put(
            Map<String, CompatibilityProfileNotice> target,
            CompatibilityProfileNotice notice
    ) {
        target.putIfAbsent(notice.code(), notice);
    }

    private static String displayRoot(SourceCompatibilityProfile profile) {
        return profile.moduleId().isBlank() ? profile.sourceRootId() : profile.moduleId();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
