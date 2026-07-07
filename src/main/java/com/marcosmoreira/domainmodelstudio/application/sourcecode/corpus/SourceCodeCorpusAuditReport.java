package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import java.util.List;

/** Reporte determinista de auditoría del corpus. */
public record SourceCodeCorpusAuditReport(String corpusRevision, List<SourceCodeCorpusCaseResult> cases) {
    public SourceCodeCorpusAuditReport {
        corpusRevision = corpusRevision == null ? "" : corpusRevision.strip();
        cases = List.copyOf(cases == null ? List.of() : cases);
    }
    public boolean passed() { return cases.stream().allMatch(SourceCodeCorpusCaseResult::passed); }
    public long failureCount() { return cases.stream().mapToLong(SourceCodeCorpusCaseResult::failureCount).sum(); }
}
