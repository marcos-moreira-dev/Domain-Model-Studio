package com.marcosmoreira.domainmodelstudio.application.release;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Contrato vivo del cierre local de release candidate.
 *
 * <p>La clase no declara que un RC esté aprobado. Solo centraliza el orden, los
 * comandos y las evidencias mínimas para que scripts, documentación y tests no
 * cuenten historias distintas.</p>
 */
public final class ReleaseCandidateReadinessChecklist {

    private final List<ReleaseCandidateStage> stages;

    public ReleaseCandidateReadinessChecklist() {
        this.stages = List.of(
                new ReleaseCandidateStage(
                        "RC-01",
                        "Base automatizada verde",
                        List.of(
                                "scripts\\00-verificar-entorno.bat",
                                "scripts\\02-ejecutar-tests.bat",
                                "scripts\\13-revalidacion-local-completa.bat",
                                "scripts\\17-smoke-motor-codigo-uml.bat"),
                        List.of(
                                ReleaseCandidateEvidence.script("scripts/00-verificar-entorno.bat", "Verifica Java 21, Maven, jpackage y PowerShell."),
                                ReleaseCandidateEvidence.script("scripts/02-ejecutar-tests.bat", "Ejecuta la suite automatizada."),
                                ReleaseCandidateEvidence.script("scripts/13-revalidacion-local-completa.bat", "Integra entorno, tests, smoke render, métricas y smoke focal del motor."),
                                ReleaseCandidateEvidence.script("scripts/17-smoke-motor-codigo-uml.bat", "Ejecuta la regresión focal Java + TypeScript + Python."),
                                ReleaseCandidateEvidence.script("scripts/internal/verify-sourcecode-release-contract.bat", "Verifica corpus, snapshots y documentación viva del motor."),
                                ReleaseCandidateEvidence.document("docs/sourcecode/ESTADO_MOTOR_CODIGO_UML.md", "Estado vivo y alcance actual del motor."),
                                ReleaseCandidateEvidence.document("docs/sourcecode/SMOKE_RELEASE_MOTOR_CODIGO_UML.md", "Guía focal de smoke del motor código a UML."),
                                ReleaseCandidateEvidence.generatedArtifact("target/smoke-render/SMOKE_RENDER_AUTOMATICO.md", "Reporte generado por el smoke SVG automático."),
                                ReleaseCandidateEvidence.generatedArtifact("target/smoke-render/contact_sheet.html", "Contact sheet visual de SVG oficiales."),
                                ReleaseCandidateEvidence.manualReport("docs/testeo/reportes/REPORTE_REVALIDACION_LOCAL_COMPLETA.md", "Reporte humano de la revalidación local.")),
                        false),
                new ReleaseCandidateStage(
                        "RC-02",
                        "Smoke manual mínimo de producto",
                        List.of("mvn javafx:run"),
                        List.of(
                                ReleaseCandidateEvidence.document("docs/testeo/UI_SMOKE_MINIMO_EJECUTABLE.md", "Guía humana mínima de interfaz."),
                                ReleaseCandidateEvidence.manualReport("docs/testeo/reportes/REPORTE_SMOKE_UI_MINIMO.md", "Reporte humano del smoke UI mínimo."),
                                ReleaseCandidateEvidence.document("docs/testeo/SMOKE_FINAL_RC_LOCAL.md", "Guía final agregada de smoke RC local."),
                                ReleaseCandidateEvidence.manualReport("docs/testeo/reportes/REPORTE_SMOKE_FINAL_RC_LOCAL.md", "Reporte final agregado de smoke RC local."),
                                ReleaseCandidateEvidence.document("docs/tandas/SMOKE_UX_REGRESION_VISUAL_TANDA_014.md", "Guía de regresión visual UX post Tanda 014."),
                                ReleaseCandidateEvidence.manualReport("docs/tandas/REPORTE_SMOKE_UX_VISUAL_TANDA_014.md", "Reporte humano de regresión visual UX post Tanda 014.")),
                        true),
                new ReleaseCandidateStage(
                        "RC-03",
                        "App-image verificable",
                        List.of("scripts\\14-app-image-completa.bat"),
                        List.of(
                                ReleaseCandidateEvidence.script("scripts/14-app-image-completa.bat", "Genera y verifica app-image."),
                                ReleaseCandidateEvidence.document("docs/tandas/APP_IMAGE_SMOKE_TANDA_38.md", "Guía de smoke app-image."),
                                ReleaseCandidateEvidence.manualReport("docs/tandas/REPORTE_APP_IMAGE_TANDA_38.md", "Reporte manual app-image."),
                                ReleaseCandidateEvidence.generatedArtifact("dist/staging/APP_IMAGE_MANIFEST.txt", "Manifiesto app-image con hash y tamaño."),
                                ReleaseCandidateEvidence.generatedLog("dist/logs/jpackage-app-image.log", "Log de jpackage app-image.")),
                        true),
                new ReleaseCandidateStage(
                        "RC-04",
                        "MSI verificable",
                        List.of("scripts\\15-msi-completo.bat"),
                        List.of(
                                ReleaseCandidateEvidence.script("scripts/15-msi-completo.bat", "Genera MSI a partir de app-image validada."),
                                ReleaseCandidateEvidence.document("docs/tandas/MSI_SMOKE_TANDA_39.md", "Guía de smoke MSI."),
                                ReleaseCandidateEvidence.manualReport("docs/tandas/REPORTE_MSI_TANDA_39.md", "Reporte manual MSI."),
                                ReleaseCandidateEvidence.generatedArtifact("dist/installer/MSI_MANIFEST.txt", "Manifiesto MSI con hash y tamaño."),
                                ReleaseCandidateEvidence.generatedLog("dist/logs/jpackage-msi.log", "Log de jpackage MSI.")),
                        true),
                new ReleaseCandidateStage(
                        "RC-05",
                        "Cierre RC local",
                        List.of("scripts\\16-release-candidate.bat"),
                        List.of(
                                ReleaseCandidateEvidence.script("scripts/16-release-candidate.bat", "Orquesta el flujo RC local completo."),
                                ReleaseCandidateEvidence.script("scripts/internal/verify-release-candidate.bat", "Verifica artefactos y prepara manifiesto RC."),
                                ReleaseCandidateEvidence.script("scripts/internal/verify-final-smoke-docs.bat", "Verifica que las guías/reportes finales existan y no aprueben por defecto."),
                                ReleaseCandidateEvidence.script("scripts/internal/verify-ux-regression-docs.bat", "Verifica guías y reportes de regresión visual UX."),
                                ReleaseCandidateEvidence.document("docs/release/RELEASE_CANDIDATE_0_0_1.md", "Contrato de alcance y evidencia requerida."),
                                ReleaseCandidateEvidence.document("docs/release/LIMITACIONES_CONOCIDAS_0_0_1.md", "Limitaciones conocidas vigentes."),
                                ReleaseCandidateEvidence.document("docs/testeo/INSTALABLE_WINDOWS_RC_GUIA.md", "Guía instalable Windows RC."),
                                ReleaseCandidateEvidence.manualReport("docs/testeo/reportes/REPORTE_INSTALABLE_WINDOWS_RC.md", "Reporte humano final del instalable."),
                                ReleaseCandidateEvidence.generatedArtifact("dist/release/RELEASE_CANDIDATE_MANIFEST.txt", "Manifiesto final del RC con hashes."),
                                ReleaseCandidateEvidence.generatedLog("dist/release/logs", "Copia de logs relevantes del cierre.")),
                        true)
        );
    }

    public List<ReleaseCandidateStage> stages() {
        return stages;
    }

    public List<String> publicCommands() {
        return stages.stream().flatMap(stage -> stage.commands().stream()).distinct().toList();
    }

    public List<String> sourceControlledEvidencePaths() {
        return evidence().stream()
                .filter(ReleaseCandidateEvidence::sourceControlled)
                .map(ReleaseCandidateEvidence::path)
                .distinct()
                .toList();
    }

    public List<String> generatedEvidencePaths() {
        return evidence().stream()
                .filter(evidence -> !evidence.sourceControlled())
                .map(ReleaseCandidateEvidence::path)
                .distinct()
                .toList();
    }

    public List<String> manualReportPaths() {
        return evidence().stream()
                .filter(evidence -> evidence.kind() == ReleaseCandidateEvidenceKind.MANUAL_REPORT)
                .map(ReleaseCandidateEvidence::path)
                .distinct()
                .toList();
    }

    public List<ReleaseCandidateReadinessIssue> auditSourceControlledFiles(Path root) {
        List<ReleaseCandidateReadinessIssue> issues = new ArrayList<>();
        for (String path : sourceControlledEvidencePaths()) {
            if (!Files.exists(root.resolve(path))) {
                issues.add(ReleaseCandidateReadinessIssue.error(path, "Falta evidencia versionada del flujo RC."));
            }
        }
        for (String report : manualReportPaths()) {
            Path file = root.resolve(report);
            if (!Files.exists(file)) {
                continue;
            }
            try {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                if (!text.contains("Pendiente") && !text.contains("No aprobado") && !text.contains("Aprobado")) {
                    issues.add(ReleaseCandidateReadinessIssue.warning(report, "El reporte no declara estado manual visible."));
                }
                if (text.contains("Aprobado automáticamente") || text.contains("Aprobado automaticamente")) {
                    issues.add(ReleaseCandidateReadinessIssue.error(report, "Un reporte manual no debe aprobarse automáticamente."));
                }
            } catch (IOException exception) {
                issues.add(ReleaseCandidateReadinessIssue.error(report, "No se pudo leer el reporte manual: " + exception.getMessage()));
            }
        }
        return issues;
    }

    private List<ReleaseCandidateEvidence> evidence() {
        Set<ReleaseCandidateEvidence> result = new LinkedHashSet<>();
        for (ReleaseCandidateStage stage : stages) {
            result.addAll(stage.evidence());
        }
        return List.copyOf(result);
    }
}
