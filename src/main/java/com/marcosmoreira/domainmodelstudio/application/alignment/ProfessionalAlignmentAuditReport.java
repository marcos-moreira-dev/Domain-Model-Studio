package com.marcosmoreira.domainmodelstudio.application.alignment;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Resultado inmutable de una auditoría de alineación profesional del producto. */
public record ProfessionalAlignmentAuditReport(List<ProfessionalAlignmentFinding> findings) {

    public ProfessionalAlignmentAuditReport {
        Objects.requireNonNull(findings, "findings");
        findings = findings.stream()
                .sorted(Comparator
                        .comparing(ProfessionalAlignmentFinding::severity)
                        .thenComparing(ProfessionalAlignmentFinding::code)
                        .thenComparing(finding -> finding.diagramTypeId().value()))
                .toList();
    }

    public boolean passed() {
        return findings.isEmpty();
    }

    public boolean hasBlockers() {
        return findings.stream().anyMatch(finding -> finding.severity() == ProfessionalAlignmentSeverity.BLOCKER);
    }

    public long countBySeverity(ProfessionalAlignmentSeverity severity) {
        Objects.requireNonNull(severity, "severity");
        return findings.stream().filter(finding -> finding.severity() == severity).count();
    }
}
