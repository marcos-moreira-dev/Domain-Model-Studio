package com.marcosmoreira.domainmodelstudio.infrastructure.resources;

import com.marcosmoreira.domainmodelstudio.application.resources.AiResourceCatalog;
import com.marcosmoreira.domainmodelstudio.application.resources.AiResourceDescriptor;
import com.marcosmoreira.domainmodelstudio.application.resources.AiResourceExportResult;
import com.marcosmoreira.domainmodelstudio.application.resources.ExportAiResourcesUseCase;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Exporta recursos IA registrados desde el classpath hacia una carpeta elegida por el usuario.
 *
 * <p>Genera un índice canónico y copia gramáticas, plantillas, ejemplos y prompts sin
 * alterar su contenido. Este exportador no importa proyectos: entrega materiales para
 * que una IA produzca Markdown compatible y para que el usuario revise el contrato.</p>
 */
public final class ClasspathAiResourceExporter implements ExportAiResourcesUseCase {

    public static final String INDEX_FILE_NAME = "00_indice_recursos_ia.md";
    public static final String LIVING_MAP_FILE_NAME = "01_mapa_vivo_recursos_ia.md";

    private final AiResourceCatalog catalog;
    private final ClassLoader classLoader;

    public ClasspathAiResourceExporter(AiResourceCatalog catalog) {
        this(catalog, ClasspathAiResourceExporter.class.getClassLoader());
    }

    public ClasspathAiResourceExporter(AiResourceCatalog catalog, ClassLoader classLoader) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.classLoader = Objects.requireNonNull(classLoader, "classLoader");
    }

    @Override
    public AiResourceExportResult exportTo(Path destinationFolder) throws IOException {
        Objects.requireNonNull(destinationFolder, "destinationFolder");
        Files.createDirectories(destinationFolder);

        List<AiResourceDescriptor> resources = catalog.findAllExportable();
        List<String> exportedFiles = new ArrayList<>();

        Path indexFile = destinationFolder.resolve(INDEX_FILE_NAME);
        Files.writeString(indexFile, AiResourceExportManifestBuilder.buildIndex(resources), StandardCharsets.UTF_8);
        exportedFiles.add(INDEX_FILE_NAME);

        Path livingMapFile = destinationFolder.resolve(LIVING_MAP_FILE_NAME);
        Files.writeString(livingMapFile, AiResourceExportManifestBuilder.buildLivingMap(resources), StandardCharsets.UTF_8);
        exportedFiles.add(LIVING_MAP_FILE_NAME);

        for (AiResourceDescriptor resource : resources) {
            copyResource(resource, destinationFolder.resolve(resource.fileName()));
            exportedFiles.add(resource.fileName());
        }

        return new AiResourceExportResult(destinationFolder, exportedFiles);
    }

    private void copyResource(AiResourceDescriptor resource, Path destinationFile) throws IOException {
        Path parent = destinationFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (InputStream stream = classLoader.getResourceAsStream(resource.classpathLocation())) {
            if (stream == null) {
                throw new IOException("Recurso interno no encontrado: " + resource.classpathLocation());
            }
            Files.copy(stream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

}
