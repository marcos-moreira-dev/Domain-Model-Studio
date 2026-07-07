package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.nio.file.Path;

/**
 * Ubicación auditable de un elemento detectado en código fuente.
 *
 * <p>El modelo neutral no obliga a todos los motores a conocer líneas/columnas exactas desde el día uno;
 * cuando un parser no puede calcularlas, debe usar {@link #none()} y conservar igualmente el resto del modelo.</p>
 */
public record ParsedCodeSourceSpan(
        Path sourcePath,
        int startLine,
        int startColumn,
        int endLine,
        int endColumn
) {
    private static final ParsedCodeSourceSpan NONE = new ParsedCodeSourceSpan(null, -1, -1, -1, -1);

    public ParsedCodeSourceSpan {
        startLine = normalizePosition(startLine);
        startColumn = normalizePosition(startColumn);
        endLine = normalizePosition(endLine);
        endColumn = normalizePosition(endColumn);
        if (startLine > 0 && endLine > 0 && endLine < startLine) {
            endLine = startLine;
        }
        if (startLine == endLine && startColumn > 0 && endColumn > 0 && endColumn < startColumn) {
            endColumn = startColumn;
        }
    }

    public static ParsedCodeSourceSpan none() {
        return NONE;
    }

    public static ParsedCodeSourceSpan line(Path sourcePath, int line) {
        return new ParsedCodeSourceSpan(sourcePath, line, -1, line, -1);
    }

    public boolean isKnown() {
        return sourcePath != null || startLine > 0 || endLine > 0;
    }

    public String compactLabel() {
        if (!isKnown()) {
            return "";
        }
        String path = sourcePath == null ? "" : sourcePath.toString().replace('\\', '/');
        if (startLine <= 0) {
            return path;
        }
        String linePart = endLine > 0 && endLine != startLine ? startLine + "-" + endLine : Integer.toString(startLine);
        return path.isBlank() ? "L" + linePart : path + ":L" + linePart;
    }

    private static int normalizePosition(int value) {
        return value <= 0 ? -1 : value;
    }
}
