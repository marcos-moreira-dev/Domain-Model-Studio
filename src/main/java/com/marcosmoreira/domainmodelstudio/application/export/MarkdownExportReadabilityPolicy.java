package com.marcosmoreira.domainmodelstudio.application.export;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Normaliza Markdown exportado para que sea legible en revisión humana y estable para reimportación.
 *
 * <p>La política no interpreta el diagrama: aplica reglas editoriales transversales que evitan salidas
 * con saltos excesivos, espacios finales o frontmatter pegado al cuerpo. Así los exportadores concretos
 * pueden concentrarse en semántica y esta capa conserva el acabado documental.</p>
 */
public final class MarkdownExportReadabilityPolicy {

    private static final Pattern TRAILING_SPACES = Pattern.compile("[ \\t]+(?=\\n)");
    private static final Pattern EXCESSIVE_BLANK_LINES = Pattern.compile("\\n{4,}");

    /** Devuelve Markdown listo para escribir a disco con UTF-8. */
    public String normalize(String markdown) {
        String normalized = Objects.requireNonNull(markdown, "markdown")
                .replace("\r\n", "\n")
                .replace('\r', '\n');
        normalized = TRAILING_SPACES.matcher(normalized).replaceAll("");
        normalized = ensureBlankLineAfterFrontMatter(normalized);
        normalized = EXCESSIVE_BLANK_LINES.matcher(normalized).replaceAll("\n\n\n");
        return ensureFinalNewline(normalized.stripTrailing());
    }

    /** Regla ligera de sanidad para salidas oficiales de DMS. */
    public boolean looksLikeImportableDmsMarkdown(String markdown) {
        if (markdown == null) {
            return false;
        }
        String normalized = markdown.replace("\r\n", "\n").replace('\r', '\n');
        return normalized.startsWith("---\n")
                && normalized.contains("\ndiagram_type:")
                && normalized.contains("\nimportable: true")
                && normalized.indexOf("\n---\n") > 0
                && normalized.contains("\n# ");
    }

    private static String ensureBlankLineAfterFrontMatter(String markdown) {
        if (!markdown.startsWith("---\n")) {
            return markdown;
        }
        int closing = markdown.indexOf("\n---\n", 4);
        if (closing < 0) {
            return markdown;
        }
        int bodyStart = closing + "\n---\n".length();
        if (markdown.startsWith("\n", bodyStart)) {
            return markdown;
        }
        return markdown.substring(0, bodyStart) + "\n" + markdown.substring(bodyStart);
    }

    private static String ensureFinalNewline(String text) {
        return text.endsWith("\n") ? text : text + "\n";
    }
}
