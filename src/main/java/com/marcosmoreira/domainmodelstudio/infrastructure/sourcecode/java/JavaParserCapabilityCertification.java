package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain;
import java.util.ArrayList;
import java.util.List;

/** Combina capacidad sintáctica real del javac con la certificación explícita del mapper neutral. */
final class JavaParserCapabilityCertification {
    private final JavaMapperCertificationCatalog catalog;

    JavaParserCapabilityCertification() {
        this(new JavaMapperCertificationCatalog());
    }

    JavaParserCapabilityCertification(JavaMapperCertificationCatalog catalog) {
        this.catalog = catalog == null ? new JavaMapperCertificationCatalog() : catalog;
    }

    SourceCodeParserCapability certify(JavaToolchain toolchain,
                                       SourceCodeParserBackendDescriptor descriptor,
                                       SourceLanguageVersion requested,
                                       int effectiveRelease,
                                       boolean syntaxVersionEnforced,
                                       JavaPreviewFeaturePolicy previewPolicy,
                                       String backendFinding) {
        JavaPreviewFeaturePolicy preview = previewPolicy == null
                ? JavaPreviewFeaturePolicy.disabled() : previewPolicy;
        JavaMapperCertificationAssessment assessment = catalog.assess(effectiveRelease, preview.enabled());
        List<String> findings = new ArrayList<>();
        if (backendFinding != null && !backendFinding.isBlank()) {
            findings.add(backendFinding.strip());
        }
        findings.addAll(assessment.findings());
        findings.addAll(preview.evidence());
        findings.add("Toolchain: " + toolchain.displayLabel() + ".");
        findings.addAll(toolchain.evidence());
        return new SourceCodeParserCapability(descriptor, requested, assessment.level(),
                Integer.toString(effectiveRelease), syntaxVersionEnforced, findings);
    }
}
