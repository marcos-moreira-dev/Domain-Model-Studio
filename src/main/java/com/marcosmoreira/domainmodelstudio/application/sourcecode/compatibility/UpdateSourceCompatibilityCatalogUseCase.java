package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.ArrayList;
import java.util.List;

/** Valida antes de delegar una sustitución atómica; un candidato inválido jamás llega al almacenamiento. */
public final class UpdateSourceCompatibilityCatalogUseCase {
    private final CompatibilityCatalogRepositoryPort repository;
    private final CompatibilityCatalogValidator validator;
    private final CompatibilityCatalogUpdatePolicy updatePolicy;

    public UpdateSourceCompatibilityCatalogUseCase(
            CompatibilityCatalogRepositoryPort repository,
            CompatibilityCatalogValidator validator
    ) {
        this(repository, validator, new CompatibilityCatalogUpdatePolicy());
    }

    public UpdateSourceCompatibilityCatalogUseCase(
            CompatibilityCatalogRepositoryPort repository,
            CompatibilityCatalogValidator validator,
            CompatibilityCatalogUpdatePolicy updatePolicy
    ) {
        if (repository == null || validator == null || updatePolicy == null) {
            throw new IllegalArgumentException("Repositorio, validador y política de actualización son obligatorios.");
        }
        this.repository = repository;
        this.validator = validator;
        this.updatePolicy = updatePolicy;
    }

    public CompatibilityCatalogUpdateResult update(CompatibilityCatalog candidate, String expectedSha256) {
        CompatibilityCatalogValidation validation = validator.validate(candidate);
        if (!validation.valid()) {
            List<String> messages = new ArrayList<>(validation.errors());
            messages.addAll(validation.warnings());
            CompatibilityCatalogMetadata metadata = candidate == null
                    ? CompatibilityCatalogMetadata.unspecified()
                    : candidate.metadata();
            return new CompatibilityCatalogUpdateResult(
                    CompatibilityCatalogUpdateStatus.REJECTED,
                    metadata,
                    "",
                    messages
            );
        }

        CompatibilityCatalogLoadResult current = repository.load();
        CompatibilityCatalogUpdatePolicyAssessment policy = updatePolicy.assess(current.catalog(), candidate);
        if (!policy.allowed()) {
            List<String> messages = new ArrayList<>(policy.reasons());
            messages.addAll(validation.warnings());
            return new CompatibilityCatalogUpdateResult(
                    CompatibilityCatalogUpdateStatus.REJECTED,
                    current.catalog().metadata(),
                    current.sha256(),
                    messages
            );
        }

        CompatibilityCatalogUpdateResult result = repository.replace(candidate, expectedSha256);
        if (validation.warnings().isEmpty()) {
            return result;
        }
        List<String> messages = new ArrayList<>(result.messages());
        messages.addAll(validation.warnings());
        return new CompatibilityCatalogUpdateResult(
                result.status(),
                result.activeMetadata(),
                result.sha256(),
                messages
        );
    }
}
