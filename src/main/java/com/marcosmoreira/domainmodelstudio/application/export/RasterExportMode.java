package com.marcosmoreira.domainmodelstudio.application.export;

/** Estrategia de materialización elegida para una exportación raster. */
public enum RasterExportMode {
    SINGLE_IMAGE,
    TILED_STREAMING
}
