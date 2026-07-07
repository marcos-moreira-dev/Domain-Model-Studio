package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Política transversal para decidir si una relación debe dibujarse sin revisión humana. */
public enum SourceCodeRelationDisplayPolicy {
    DEFAULT,
    REVIEW_ONLY,
    HIDDEN
}
