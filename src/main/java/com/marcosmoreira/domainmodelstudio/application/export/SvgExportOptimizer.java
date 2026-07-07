package com.marcosmoreira.domainmodelstudio.application.export;

import java.util.Objects;
import java.util.regex.Pattern;

/** Optimización transversal y conservadora de SVG antes de persistirlo. */
public final class SvgExportOptimizer {

    private static final Pattern COMMENTS = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

    public String optimize(String svg) {
        String withoutComments = COMMENTS.matcher(Objects.requireNonNull(svg, "svg")).replaceAll("");
        String normalized = withoutComments.replace("\r\n", "\n").replace('\r', '\n').strip();
        StringBuilder compact = new StringBuilder(normalized.length());
        boolean insideTag = false;
        boolean quoted = false;
        char quote = 0;
        boolean pendingWhitespace = false;
        for (int index = 0; index < normalized.length(); index++) {
            char current = normalized.charAt(index);
            if (insideTag) {
                if (quoted) {
                    compact.append(current);
                    if (current == quote) {
                        quoted = false;
                    }
                    continue;
                }
                if (current == '\'' || current == '"') {
                    appendPendingSpace(compact, pendingWhitespace);
                    pendingWhitespace = false;
                    quoted = true;
                    quote = current;
                    compact.append(current);
                    continue;
                }
                if (Character.isWhitespace(current)) {
                    pendingWhitespace = true;
                    continue;
                }
                if (current == '>') {
                    trimTrailingSpace(compact);
                    pendingWhitespace = false;
                    insideTag = false;
                    compact.append(current);
                    continue;
                }
                appendPendingSpace(compact, pendingWhitespace);
                pendingWhitespace = false;
                compact.append(current);
                continue;
            }
            if (current == '<') {
                trimWhitespaceOnlyTail(compact);
                insideTag = true;
                pendingWhitespace = false;
                compact.append(current);
            } else {
                compact.append(current);
            }
        }
        return compact.toString().strip();
    }

    private static void appendPendingSpace(StringBuilder target, boolean pendingWhitespace) {
        if (pendingWhitespace && !target.isEmpty() && target.charAt(target.length() - 1) != '<') {
            target.append(' ');
        }
    }

    private static void trimTrailingSpace(StringBuilder value) {
        while (!value.isEmpty() && value.charAt(value.length() - 1) == ' ') {
            value.setLength(value.length() - 1);
        }
    }

    private static void trimWhitespaceOnlyTail(StringBuilder value) {
        int index = value.length() - 1;
        while (index >= 0 && Character.isWhitespace(value.charAt(index))) {
            index--;
        }
        if (index >= 0 && value.charAt(index) == '>') {
            value.setLength(index + 1);
        }
    }
}
