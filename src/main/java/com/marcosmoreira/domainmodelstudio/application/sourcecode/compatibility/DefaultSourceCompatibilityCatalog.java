package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies.ANGULAR;
import static com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies.JAVA;
import static com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies.SPRING_BOOT;
import static com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies.TYPESCRIPT;

/**
 * Semilla conservadora del catálogo. Las reglas están desacopladas de los parsers y deben actualizarse
 * con fuentes oficiales; una versión no cubierta produce UNKNOWN, nunca una compatibilidad inventada.
 */
public final class DefaultSourceCompatibilityCatalog {
    private static final String ANGULAR_VERSIONS = "https://angular.dev/reference/versions";
    private static final String SPRING_BOOT_27 = "https://docs.spring.io/spring-boot/docs/2.7.18/reference/html/getting-started.html";
    private static final String SPRING_BOOT_30 = "https://docs.spring.io/spring-boot/docs/3.0.x/reference/htmlsingle/";
    private static final String SPRING_BOOT_32 = "https://docs.spring.io/spring-boot/docs/3.2.2/reference/html/getting-started.html";
    private static final String SPRING_BOOT_33 = "https://docs.spring.io/spring-boot/3.3/system-requirements.html";
    private static final String SPRING_BOOT_34 = "https://docs.spring.io/spring-boot/3.4/system-requirements.html";
    private static final String SPRING_BOOT_35 = "https://docs.spring.io/spring-boot/3.5/system-requirements.html";
    private static final String SPRING_BOOT_40 = "https://docs.spring.io/spring-boot/4.0/system-requirements.html";
    private static final String SPRING_BOOT_CURRENT = "https://docs.spring.io/spring-boot/system-requirements.html";

    private DefaultSourceCompatibilityCatalog() {
    }

    public static CompatibilityCatalog create() {
        List<CompatibilityRule> rules = new ArrayList<>();
        addAngularTypeScriptRules(rules);
        addSpringBootJavaRules(rules);
        return new CompatibilityCatalog(
                new CompatibilityCatalogMetadata(
                        "dms-default-source-compatibility",
                        "2026.07.03",
                        LocalDate.of(2026, 7, 3),
                        "Semilla conservadora verificada contra documentación oficial; cobertura parcial por diseño."
                ),
                rules
        );
    }

    private static void addAngularTypeScriptRules(List<CompatibilityRule> rules) {
        rules.add(rule("angular-22-ts", ANGULAR, range("22.0", "22.1"), TYPESCRIPT, range("6.0", "6.1"), ANGULAR_VERSIONS));
        rules.add(rule("angular-21-ts", ANGULAR, range("21.0", "21.3"), TYPESCRIPT, range("5.9", "6.0"), ANGULAR_VERSIONS));
        rules.add(rule("angular-20.2-20.3-ts", ANGULAR, range("20.2", "20.4"), TYPESCRIPT, range("5.8", "6.0"), ANGULAR_VERSIONS));
        rules.add(rule("angular-20.0-20.1-ts", ANGULAR, range("20.0", "20.2"), TYPESCRIPT, range("5.8", "5.9"), ANGULAR_VERSIONS));
        rules.add(rule("angular-19.2-ts", ANGULAR, range("19.2", "19.3"), TYPESCRIPT, range("5.5", "5.9"), ANGULAR_VERSIONS));
        rules.add(rule("angular-19.1-ts", ANGULAR, range("19.1", "19.2"), TYPESCRIPT, range("5.5", "5.8"), ANGULAR_VERSIONS));
        rules.add(rule("angular-19.0-ts", ANGULAR, range("19.0", "19.1"), TYPESCRIPT, range("5.5", "5.7"), ANGULAR_VERSIONS));
        rules.add(rule("angular-18.1-18.2-ts", ANGULAR, range("18.1", "18.3"), TYPESCRIPT, range("5.4", "5.6"), ANGULAR_VERSIONS));
        rules.add(rule("angular-18.0-ts", ANGULAR, range("18.0", "18.1"), TYPESCRIPT, range("5.4", "5.5"), ANGULAR_VERSIONS));
        rules.add(rule("angular-17.3-ts", ANGULAR, range("17.3", "17.4"), TYPESCRIPT, range("5.2", "5.5"), ANGULAR_VERSIONS));
    }

    private static void addSpringBootJavaRules(List<CompatibilityRule> rules) {
        // Reglas exactas cuando la fuente oficial consultada describe un patch concreto.
        // Esto evita extrapolar silenciosamente requisitos a toda una línea minor.
        rules.add(rule("spring-boot-2.7.18-java", SPRING_BOOT, CompatibilityVersionRange.exact("2.7.18"), JAVA,
                CompatibilityVersionRange.closed("8", "21"), SPRING_BOOT_27));
        rules.add(rule("spring-boot-3.0.13-java", SPRING_BOOT, CompatibilityVersionRange.exact("3.0.13"), JAVA,
                CompatibilityVersionRange.closed("17", "21"), SPRING_BOOT_30));
        rules.add(rule("spring-boot-3.2.2-java", SPRING_BOOT, CompatibilityVersionRange.exact("3.2.2"), JAVA,
                CompatibilityVersionRange.closed("17", "21"), SPRING_BOOT_32));
        rules.add(rule("spring-boot-3.3.13-java", SPRING_BOOT, CompatibilityVersionRange.exact("3.3.13"), JAVA,
                CompatibilityVersionRange.closed("17", "23"), SPRING_BOOT_33));
        rules.add(rule("spring-boot-3.4.13-java", SPRING_BOOT, CompatibilityVersionRange.exact("3.4.13"), JAVA,
                CompatibilityVersionRange.closed("17", "24"), SPRING_BOOT_34));
        rules.add(rule("spring-boot-3.5.15-java", SPRING_BOOT, CompatibilityVersionRange.exact("3.5.15"), JAVA,
                CompatibilityVersionRange.closed("17", "25"), SPRING_BOOT_35));
        rules.add(rule("spring-boot-4.0.7-java", SPRING_BOOT, CompatibilityVersionRange.exact("4.0.7"), JAVA,
                CompatibilityVersionRange.closed("17", "26"), SPRING_BOOT_40));
        rules.add(rule("spring-boot-4.1.0-java", SPRING_BOOT, CompatibilityVersionRange.exact("4.1.0"), JAVA,
                CompatibilityVersionRange.closed("17", "26"), SPRING_BOOT_CURRENT));
    }

    private static CompatibilityVersionRange range(String minimum, String maximumExclusive) {
        return CompatibilityVersionRange.closedOpen(minimum, maximumExclusive);
    }

    private static CompatibilityRule rule(
            String id,
            CompatibilityTechnology subject,
            CompatibilityVersionRange subjectRange,
            CompatibilityTechnology required,
            CompatibilityVersionRange requiredRange,
            String reference
    ) {
        return new CompatibilityRule(
                id,
                subject,
                subjectRange,
                required,
                requiredRange,
                "Regla semilla obtenida de la matriz/requisitos oficiales del proveedor.",
                reference
        );
    }
}
