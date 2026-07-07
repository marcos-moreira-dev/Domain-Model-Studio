package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

/** Métricas acumuladas y observables del caché incremental de parsing. */
public record SourceCodeIncrementalCacheStats(
        long hits,
        long misses,
        long stores,
        long evictions,
        long bypasses,
        int entries,
        long retainedModelItems
) {
    public SourceCodeIncrementalCacheStats {
        if (hits < 0 || misses < 0 || stores < 0 || evictions < 0 || bypasses < 0
                || entries < 0 || retainedModelItems < 0) {
            throw new IllegalArgumentException("Las métricas del caché incremental no pueden ser negativas.");
        }
    }

    public long lookups() {
        return hits + misses;
    }

    public double hitRatio() {
        long total = lookups();
        return total == 0 ? 0.0d : (double) hits / total;
    }

    public static SourceCodeIncrementalCacheStats empty() {
        return new SourceCodeIncrementalCacheStats(0, 0, 0, 0, 0, 0, 0);
    }
}
