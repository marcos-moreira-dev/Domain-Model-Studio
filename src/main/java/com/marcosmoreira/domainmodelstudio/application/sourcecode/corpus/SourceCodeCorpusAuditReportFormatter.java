package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

/** Formato textual estable para CI, revisión humana y snapshots de la matriz. */
public final class SourceCodeCorpusAuditReportFormatter {
    public String format(SourceCodeCorpusAuditReport report) {
        if (report == null) throw new IllegalArgumentException("report no puede ser nulo.");
        StringBuilder out = new StringBuilder();
        out.append("CORPUS revision=").append(report.corpusRevision())
                .append(" status=").append(report.passed() ? "PASS" : "FAIL")
                .append(" failures=").append(report.failureCount()).append('\n');
        for (SourceCodeCorpusCaseResult item : report.cases()) {
            out.append("CASE ").append(item.caseId())
                    .append(" status=").append(item.passed() ? "PASS" : "FAIL")
                    .append(" failures=").append(item.failureCount()).append('\n');
            for (SourceCodeCorpusExpectationResult expectation : item.expectations()) {
                out.append("  ").append(expectation.passed() ? "PASS" : "FAIL")
                        .append(' ').append(expectation.expectation().kind())
                        .append(" :: ").append(expectation.detail()).append('\n');
            }
        }
        return out.toString();
    }
}
