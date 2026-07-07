package com.marcosmoreira.domainmodelstudio.application.export;

import java.util.Objects;

/**
 * Preflight mínimo para SVG exportado como documento técnico.
 *
 * <p>No reemplaza al exportador visual. Solo impide escribir archivos que no tengan contrato documental
 * básico: raíz SVG, viewBox, tamaño explícito y metadatos de procedencia.</p>
 */
public final class SvgExportReadabilityPolicy {

    public String normalizeAndValidate(String svg) {
        String normalized = Objects.requireNonNull(svg, "svg")
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .stripTrailing();
        if (!normalized.startsWith("<?xml")) {
            throw new IllegalArgumentException("El SVG exportado debe iniciar con declaración XML.");
        }
        require(normalized.contains("<svg "), "El SVG exportado debe tener elemento raíz <svg>.");
        require(normalized.contains("width=\"") && normalized.contains("height=\""),
                "El SVG exportado debe tener ancho y alto explícitos.");
        require(normalized.contains("viewBox=\""), "El SVG exportado debe tener viewBox para escalado documental.");
        require(normalized.contains("<metadata>") && normalized.contains("generated-by=Domain Model Studio"),
                "El SVG exportado debe declarar metadatos de procedencia.");
        return normalized + "\n";
    }

    public boolean looksDocumentary(String svg) {
        if (svg == null) {
            return false;
        }
        String normalized = svg.replace("\r\n", "\n").replace('\r', '\n');
        return normalized.startsWith("<?xml")
                && normalized.contains("<svg ")
                && normalized.contains("viewBox=\"")
                && normalized.contains("<metadata>")
                && normalized.contains("generated-by=Domain Model Studio");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
