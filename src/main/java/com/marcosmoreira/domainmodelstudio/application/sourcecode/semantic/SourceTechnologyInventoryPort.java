package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;

/** Puerto para inventariar dependencias sin acoplar aplicación al sistema de archivos. */
public interface SourceTechnologyInventoryPort {
    SourceTechnologyInventory detect(SourceCodeImportRequest request, SourceScanResult scan);
}
