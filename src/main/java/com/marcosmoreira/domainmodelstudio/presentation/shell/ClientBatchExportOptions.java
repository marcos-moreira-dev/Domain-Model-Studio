package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportMode;
import java.nio.file.Path;
import java.util.Objects;

/** Opciones elegidas por el usuario para exportar proyectos abiertos. */
record ClientBatchExportOptions(
        Path destinationRoot,
        ClientBatchExportMode mode,
        boolean includeSvg,
        boolean includeMarkdown,
        boolean generateReadmeIndex,
        boolean openFolderWhenFinished
) {

    ClientBatchExportOptions {
        Objects.requireNonNull(destinationRoot, "destinationRoot");
        mode = mode == null ? ClientBatchExportMode.FINAL_DELIVERABLES_FLAT : mode;
    }
}
