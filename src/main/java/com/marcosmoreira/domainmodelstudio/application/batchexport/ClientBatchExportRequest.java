package com.marcosmoreira.domainmodelstudio.application.batchexport;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Solicitud de exportación por lote de los proyectos abiertos. */
public record ClientBatchExportRequest(
        String clientName,
        Path destinationRoot,
        List<OpenProjectExportItem> items,
        ClientBatchExportMode mode,
        boolean includeSvg,
        boolean includeMarkdown,
        boolean generateReadmeIndex
) {

    public ClientBatchExportRequest(String clientName, Path destinationRoot, List<OpenProjectExportItem> items) {
        this(clientName, destinationRoot, items, ClientBatchExportMode.COMPLETE_PACKAGE);
    }

    public ClientBatchExportRequest(String clientName, Path destinationRoot, List<OpenProjectExportItem> items,
                                    ClientBatchExportMode mode) {
        this(clientName, destinationRoot, items, mode,
                mode == ClientBatchExportMode.COMPLETE_PACKAGE || mode == ClientBatchExportMode.EDITABLES_ONLY,
                mode == ClientBatchExportMode.COMPLETE_PACKAGE || mode == ClientBatchExportMode.EDITABLES_ONLY,
                true);
    }

    public ClientBatchExportRequest {
        clientName = clientName == null || clientName.isBlank() ? "proyectos_abiertos" : clientName.strip();
        Objects.requireNonNull(destinationRoot, "destinationRoot");
        items = List.copyOf(Objects.requireNonNull(items, "items"));
        mode = mode == null ? ClientBatchExportMode.COMPLETE_PACKAGE : mode;
        if (items.isEmpty()) {
            throw new IllegalArgumentException("La exportación por lote requiere al menos un proyecto abierto.");
        }
    }
}
