package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/** Estado auditable de la decisión tomada por el pipeline para una raíz/lenguaje. */
public enum SourceCodeParserExecutionStatus {
    EXECUTED,
    REJECTED,
    UNAVAILABLE
}
