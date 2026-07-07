package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import java.util.Objects;
import java.util.prefs.Preferences;

/** Preferencias persistentes de umbrales para tamaño físico de archivos fuente. */
public final class UmlClassSourceSizeIndicatorSettings {
    public static final int DEFAULT_WARNING_THRESHOLD = 500;
    public static final int DEFAULT_CRITICAL_THRESHOLD = 800;
    public static final int MIN_THRESHOLD = 1;
    public static final int MAX_THRESHOLD = 100_000;

    private static final String NODE = "/com/marcosmoreira/domainmodelstudio/umlclass/source-size-indicators";
    private static final String WARNING_KEY = "warningPhysicalLines";
    private static final String CRITICAL_KEY = "criticalPhysicalLines";
    private static final UmlClassSourceSizeIndicatorSettings SHARED =
            new UmlClassSourceSizeIndicatorSettings(Preferences.userRoot().node(NODE));

    private final Preferences preferences;

    public UmlClassSourceSizeIndicatorSettings(Preferences preferences) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    public static UmlClassSourceSizeIndicatorSettings shared() {
        return SHARED;
    }

    public synchronized int warningThreshold() {
        int warning = clamp(readInt(WARNING_KEY, DEFAULT_WARNING_THRESHOLD));
        int critical = criticalThresholdRaw();
        return warning < critical ? warning : Math.max(MIN_THRESHOLD, critical - 1);
    }

    public synchronized int criticalThreshold() {
        int warning = warningThresholdRaw();
        int critical = criticalThresholdRaw();
        return critical > warning ? critical : Math.min(MAX_THRESHOLD, warning + 1);
    }

    public synchronized void setWarningThreshold(int value) {
        int warning = clamp(value);
        int critical = criticalThreshold();
        writeInt(WARNING_KEY, warning);
        if (warning >= critical) {
            writeInt(CRITICAL_KEY, Math.min(MAX_THRESHOLD, warning + 1));
        }
    }

    public synchronized void setCriticalThreshold(int value) {
        int critical = clamp(value);
        int warning = warningThreshold();
        writeInt(CRITICAL_KEY, critical);
        if (critical <= warning) {
            writeInt(WARNING_KEY, Math.max(MIN_THRESHOLD, critical - 1));
        }
    }

    public synchronized Thresholds thresholds() {
        return new Thresholds(warningThreshold(), criticalThreshold());
    }

    private int warningThresholdRaw() {
        return clamp(readInt(WARNING_KEY, DEFAULT_WARNING_THRESHOLD));
    }

    private int criticalThresholdRaw() {
        return clamp(readInt(CRITICAL_KEY, DEFAULT_CRITICAL_THRESHOLD));
    }

    private int readInt(String key, int fallback) {
        try {
            return preferences.getInt(key, fallback);
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private void writeInt(String key, int value) {
        try {
            preferences.putInt(key, value);
        } catch (RuntimeException ignored) {
            // La sesión sigue operativa aunque el entorno no permita persistir preferencias.
        }
    }

    private static int clamp(int value) {
        return Math.max(MIN_THRESHOLD, Math.min(MAX_THRESHOLD, value));
    }

    public record Thresholds(int warning, int critical) {
        public Thresholds {
            warning = clamp(warning);
            critical = clamp(critical);
            if (critical <= warning) {
                critical = Math.min(MAX_THRESHOLD, warning + 1);
            }
        }
    }
}
