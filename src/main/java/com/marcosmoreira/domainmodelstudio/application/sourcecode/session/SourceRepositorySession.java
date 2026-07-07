package com.marcosmoreira.domainmodelstudio.application.sourcecode.session;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifest;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Sesión efímera de un repositorio importado a UML.
 *
 * <p>Retiene en memoria el resultado detallado del parsing para que la edición visual no tenga
 * que volver a escanear ni parsear el disco. Al cerrarse libera la referencia pesada al modelo
 * neutral y deja de aceptar lecturas.</p>
 */
public final class SourceRepositorySession implements AutoCloseable {
    private final String sessionId;
    private final SourceRepositoryIdentity repositoryIdentity;
    private final SourceCodeImportRequest importRequest;
    private SourceCodeParseOutcome parseOutcome;

    private SourceRepositorySession(
            String sessionId,
            SourceRepositoryIdentity repositoryIdentity,
            SourceCodeImportRequest importRequest,
            SourceCodeParseOutcome parseOutcome
    ) {
        this.sessionId = requireText(sessionId, "sessionId");
        this.repositoryIdentity = Objects.requireNonNull(repositoryIdentity, "repositoryIdentity");
        this.importRequest = Objects.requireNonNull(importRequest, "importRequest");
        this.parseOutcome = Objects.requireNonNull(parseOutcome, "parseOutcome");
    }

    public static SourceRepositorySession open(
            SourceCodeImportRequest request,
            SourceCodeParseOutcome parseOutcome
    ) {
        Objects.requireNonNull(request, "request");
        return new SourceRepositorySession(
                UUID.randomUUID().toString(),
                SourceRepositoryIdentity.from(request.projectRoot()),
                request,
                parseOutcome);
    }

    public String sessionId() {
        return sessionId;
    }

    public SourceRepositoryIdentity repositoryIdentity() {
        return repositoryIdentity;
    }

    public SourceCodeImportRequest importRequest() {
        ensureOpen();
        return importRequest;
    }

    public ParsedCodeProject neutralProject() {
        return parseOutcome().project();
    }

    public SourceCodeParseOutcome parseOutcome() {
        ensureOpen();
        return parseOutcome;
    }

    public List<SourceRoot> sourceRoots() {
        return parseOutcome().scanResult().sourceRoots();
    }

    public List<SourceFileCandidate> sourceFiles() {
        return parseOutcome().scanResult().files();
    }

    public SourceWorkspaceManifest workspaceManifest() {
        return parseOutcome().workspaceManifest();
    }

    public boolean isOpen() {
        return parseOutcome != null;
    }

    public Optional<SourceCodeParseOutcome> parseOutcomeIfOpen() {
        return Optional.ofNullable(parseOutcome);
    }

    /** Sustituye atómicamente el snapshot residente tras un refresco manual exitoso. */
    public void replaceParseOutcome(SourceCodeParseOutcome updatedParseOutcome) {
        ensureOpen();
        parseOutcome = Objects.requireNonNull(updatedParseOutcome, "updatedParseOutcome");
    }

    @Override
    public void close() {
        parseOutcome = null;
    }

    private void ensureOpen() {
        if (!isOpen()) {
            throw new IllegalStateException("La sesión efímera del repositorio ya fue cerrada.");
        }
    }

    private static String requireText(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return normalized;
    }
}
