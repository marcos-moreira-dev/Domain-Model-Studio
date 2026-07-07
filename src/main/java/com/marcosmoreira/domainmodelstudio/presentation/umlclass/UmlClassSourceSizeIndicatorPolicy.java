package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Clasifica archivos fuente grandes usando exclusivamente líneas físicas importadas. */
final class UmlClassSourceSizeIndicatorPolicy {
    private static final Pattern PHYSICAL_LINES = Pattern.compile("(?:^|\\|)\\s*Source physical lines:\\s*(\\d+)(?:\\s*\\||$)");

    UmlClassSourceSizeIndicator evaluate(
            UmlClassNode node,
            UmlClassSourceSizeIndicatorSettings.Thresholds thresholds
    ) {
        if (node == null || thresholds == null) {
            return UmlClassSourceSizeIndicator.none();
        }
        Matcher matcher = PHYSICAL_LINES.matcher(node.notes());
        if (!matcher.find()) {
            return UmlClassSourceSizeIndicator.none();
        }
        long lines = parseLong(matcher.group(1));
        if (lines < thresholds.warning()) {
            return UmlClassSourceSizeIndicator.none();
        }
        UmlClassSourceSizeIndicator.Level level = lines >= thresholds.critical()
                ? UmlClassSourceSizeIndicator.Level.CRITICAL
                : UmlClassSourceSizeIndicator.Level.WARNING;
        String levelText = level == UmlClassSourceSizeIndicator.Level.CRITICAL ? "crítico" : "aviso";
        String tooltip = "Archivo fuente con " + lines + " líneas físicas: nivel " + levelText
                + ". Umbrales configurados: aviso " + thresholds.warning()
                + ", crítico " + thresholds.critical() + ".";
        return new UmlClassSourceSizeIndicator(level, lines, tooltip);
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return -1L;
        }
    }
}
