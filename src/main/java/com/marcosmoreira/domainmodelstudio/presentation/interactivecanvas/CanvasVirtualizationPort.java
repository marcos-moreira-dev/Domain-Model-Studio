package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Puerto opcional para activar virtualización sin contaminar adapters pequeños. */
public interface CanvasVirtualizationPort {

    CanvasVirtualizationSettings virtualizationSettings();
}
