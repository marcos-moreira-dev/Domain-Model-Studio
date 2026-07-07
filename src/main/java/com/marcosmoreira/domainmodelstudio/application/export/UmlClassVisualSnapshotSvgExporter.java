package com.marcosmoreira.domainmodelstudio.application.export;

/** Puerto vectorial para escribir exactamente un snapshot visual UML Clases. */
@FunctionalInterface
public interface UmlClassVisualSnapshotSvgExporter {
    String export(UmlClassVisualExportSnapshot snapshot);
}
