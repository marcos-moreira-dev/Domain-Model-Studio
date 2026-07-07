package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import java.util.List;

/** Resultado agregado de un caso real del corpus. */
public record SourceCodeCorpusCaseResult(String caseId, List<SourceCodeCorpusExpectationResult> expectations) {
    public SourceCodeCorpusCaseResult {
        caseId = caseId == null ? "" : caseId.strip();
        expectations = List.copyOf(expectations == null ? List.of() : expectations);
    }
    public boolean passed() { return expectations.stream().allMatch(SourceCodeCorpusExpectationResult::passed); }
    public long failureCount() { return expectations.stream().filter(item -> !item.passed()).count(); }
}
