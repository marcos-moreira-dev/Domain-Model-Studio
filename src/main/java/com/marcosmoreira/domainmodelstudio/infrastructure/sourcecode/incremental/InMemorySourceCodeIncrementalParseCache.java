package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeCachedParse;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalCacheStats;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParseCachePort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParsingScope;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeSelectiveCachedParse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.function.Function;
import java.util.function.Supplier;

/** Caché LRU efímero, acotado y thread-safe para resultados parciales de parser. */
public final class InMemorySourceCodeIncrementalParseCache implements SourceCodeIncrementalParseCachePort {
    private static final int DEFAULT_MAX_ENTRIES = 2_048;
    private static final long DEFAULT_MAX_RETAINED_MODEL_ITEMS = 250_000L;

    private final int maxEntries;
    private final long maxRetainedModelItems;
    private final Sha256SourceCodeFingerprint fingerprint = new Sha256SourceCodeFingerprint();
    private final LinkedHashMap<SourceCodeAnalysisCacheKey, CacheEntry> entries =
            new LinkedHashMap<>(32, 0.75f, true);
    private long hits;
    private long misses;
    private long stores;
    private long evictions;
    private long bypasses;
    private long retainedModelItems;

    public InMemorySourceCodeIncrementalParseCache() {
        this(DEFAULT_MAX_ENTRIES, DEFAULT_MAX_RETAINED_MODEL_ITEMS);
    }

    public InMemorySourceCodeIncrementalParseCache(int maxEntries) {
        this(maxEntries, DEFAULT_MAX_RETAINED_MODEL_ITEMS);
    }

    public InMemorySourceCodeIncrementalParseCache(int maxEntries, long maxRetainedModelItems) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("El caché incremental debe admitir al menos una entrada.");
        }
        if (maxRetainedModelItems < 1) {
            throw new IllegalArgumentException("El presupuesto de retención incremental debe ser positivo.");
        }
        this.maxEntries = maxEntries;
        this.maxRetainedModelItems = maxRetainedModelItems;
    }

    @Override
    public SourceCodeCachedParse getOrCompute(
            SourceCodeParseRequest request,
            SourceCodeParserCapability capability,
            Supplier<ParsedCodeProject> loader
    ) {
        if (loader == null) {
            throw new IllegalArgumentException("El loader del caché incremental no puede ser nulo.");
        }
        Optional<SourceCodeAnalysisCacheKey> possibleKey = fingerprint.keyFor(request, capability);
        if (possibleKey.isEmpty()) {
            synchronized (this) {
                bypasses++;
            }
            return SourceCodeCachedParse.computed(loader.get());
        }
        SourceCodeAnalysisCacheKey key = possibleKey.get();
        synchronized (this) {
            CacheEntry cached = entries.get(key);
            if (cached != null) {
                hits++;
                return SourceCodeCachedParse.hit(cached.project());
            }
            misses++;
        }

        ParsedCodeProject computed = loader.get();
        long weight = modelWeight(computed);
        if (weight > maxRetainedModelItems) {
            synchronized (this) {
                bypasses++;
            }
            return SourceCodeCachedParse.computed(computed);
        }
        synchronized (this) {
            CacheEntry raced = entries.get(key);
            if (raced != null) {
                hits++;
                return SourceCodeCachedParse.hit(raced.project());
            }
            Set<String> fileKeys = fileKeys(request);
            removeSupersededFileEntries(key, fileKeys);
            CacheEntry previous = entries.put(key, new CacheEntry(computed, weight, fileKeys));
            if (previous != null) {
                retainedModelItems -= previous.weight();
            }
            retainedModelItems += weight;
            stores++;
            evictIfNecessary();
        }
        return SourceCodeCachedParse.computed(computed);
    }

    @Override
    public SourceCodeSelectiveCachedParse getOrComputeFiles(
            SourceCodeParseRequest request,
            SourceCodeParserCapability capability,
            Function<SourceCodeParseRequest, ParsedCodeProject> loader
    ) {
        if (request == null || loader == null || request.files().isEmpty()) {
            return SourceCodeIncrementalParseCachePort.super.getOrComputeFiles(request, capability, loader);
        }
        pruneDeletedFileEntries(request);
        List<ParsedCodeProject> fragments = new ArrayList<>();
        int reused = 0;
        int reparsed = 0;
        for (SourceFileCandidate file : request.files().stream()
                .sorted(Comparator.comparing(item -> item.relativePath().toString().replace('\\', '/')))
                .toList()) {
            SourceCodeParseRequest singleFileRequest = new SourceCodeParseRequest(
                    request.sourceRoot(), request.languageVersion(), List.of(file), request.progressListener(),
                    request.compatibilityProfile(), request.parserCapability());
            SourceCodeCachedParse cached = getOrCompute(
                    singleFileRequest, capability, () -> loader.apply(singleFileRequest));
            fragments.add(cached.project());
            if (cached.cacheHit()) {
                reused++;
            } else {
                reparsed++;
            }
        }
        ParsedCodeProject merged = new ParsedCodeProjectFragmentMerger().merge(
                request.sourceRoot().displayName(), fragments);
        return new SourceCodeSelectiveCachedParse(
                merged, reused, reparsed, SourceCodeIncrementalParsingScope.FILE);
    }

    @Override
    public synchronized void invalidateSourceRoot(String sourceRootId) {
        String normalized = sourceRootId == null ? "" : sourceRootId.strip();
        if (normalized.isBlank()) {
            return;
        }
        Iterator<Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry> entry = iterator.next();
            if (entry.getKey().sourceRootId().equals(normalized)) {
                retainedModelItems -= entry.getValue().weight();
                iterator.remove();
            }
        }
    }

    @Override
    public synchronized void clear() {
        entries.clear();
        retainedModelItems = 0;
    }

    @Override
    public synchronized SourceCodeIncrementalCacheStats stats() {
        return new SourceCodeIncrementalCacheStats(
                hits, misses, stores, evictions, bypasses, entries.size(), retainedModelItems);
    }

    private void evictIfNecessary() {
        while (entries.size() > maxEntries || retainedModelItems > maxRetainedModelItems) {
            Iterator<Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry>> iterator = entries.entrySet().iterator();
            if (!iterator.hasNext()) {
                retainedModelItems = 0;
                return;
            }
            CacheEntry removed = iterator.next().getValue();
            retainedModelItems -= removed.weight();
            iterator.remove();
            evictions++;
        }
    }

    private synchronized void pruneDeletedFileEntries(SourceCodeParseRequest request) {
        Set<String> current = fileKeys(request);
        Iterator<Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry> entry = iterator.next();
            if (!entry.getKey().sourceRootId().equals(request.sourceRoot().id())
                    || entry.getKey().language() != request.languageVersion().language()
                    || entry.getValue().fileKeys().size() != 1
                    || current.containsAll(entry.getValue().fileKeys())) {
                continue;
            }
            retainedModelItems -= entry.getValue().weight();
            iterator.remove();
        }
    }

    private void removeSupersededFileEntries(SourceCodeAnalysisCacheKey currentKey, Set<String> currentFiles) {
        if (currentFiles.size() != 1) {
            return;
        }
        Iterator<Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SourceCodeAnalysisCacheKey, CacheEntry> entry = iterator.next();
            if (entry.getKey().equals(currentKey) || !entry.getKey().sourceRootId().equals(currentKey.sourceRootId())
                    || entry.getKey().language() != currentKey.language()
                    || !entry.getValue().fileKeys().equals(currentFiles)) {
                continue;
            }
            retainedModelItems -= entry.getValue().weight();
            iterator.remove();
        }
    }

    private static Set<String> fileKeys(SourceCodeParseRequest request) {
        if (request == null) {
            return Set.of();
        }
        return request.files().stream()
                .map(file -> file.relativePath().toString().replace('\\', '/'))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static long modelWeight(ParsedCodeProject project) {
        long members = project.types().stream().mapToLong(type -> type.members().size()).sum();
        return project.modules().size() + project.types().size() + project.relations().size() + members;
    }

    private record CacheEntry(ParsedCodeProject project, long weight, Set<String> fileKeys) {
    }
}
