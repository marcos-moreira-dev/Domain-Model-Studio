package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.util.List;
import java.util.Optional;

/** Resultado auditable de interpretar restricciones declarativas del proyecto. */
public record JavaToolchainRequirementResolution(
        JavaToolchainRequirement requirement,
        List<String> warnings
) {
    public JavaToolchainRequirementResolution {
        warnings = List.copyOf(warnings == null ? List.of() : warnings.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
    }

    public static JavaToolchainRequirementResolution none() {
        return new JavaToolchainRequirementResolution(null, List.of());
    }

    public Optional<JavaToolchainRequirement> requirementOptional() {
        return Optional.ofNullable(requirement).filter(JavaToolchainRequirement::constrained);
    }
}
