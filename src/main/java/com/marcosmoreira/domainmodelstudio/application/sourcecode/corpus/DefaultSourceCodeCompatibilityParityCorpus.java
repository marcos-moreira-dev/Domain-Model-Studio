package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Matriz oficial de corpus para DMS. Los casos apuntan a fixtures relativos al classpath/test tree y
 * expresan resultados observables, no detalles privados de implementación.
 */
public final class DefaultSourceCodeCompatibilityParityCorpus {
    public static final String FIXTURE_BASE = "source-import-corpus/compatibility-parity-v1";

    private DefaultSourceCodeCompatibilityParityCorpus() {
    }

    public static SourceCodeCompatibilityParityCorpus create() {
        List<SourceCodeCorpusCase> cases = new ArrayList<>();
        addLanguageVersionCases(cases);
        addFrameworkCases(cases);
        addSemanticParityCases(cases);
        return new SourceCodeCompatibilityParityCorpus(
                new SourceCodeCorpusMetadata(
                        "dms-source-compatibility-parity-corpus",
                        "2026.07.05.1",
                        LocalDate.of(2026, 7, 5),
                        "Corpus ejecutable por lenguaje, versión, framework y paridad semántica; expectativas conservadoras y auditables."
                ),
                cases
        );
    }

    private static void addLanguageVersionCases(List<SourceCodeCorpusCase> cases) {
        cases.add(caseOf("java-8-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/java8",
                SourceLanguage.JAVA, "8", "", "", List.of("java", "legacy"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("java", "8"),
                        SourceCodeCorpusExpectation.typeKind("LegacyPort", ParsedCodeTypeKind.INTERFACE),
                        SourceCodeCorpusExpectation.typeKind("LegacyService", ParsedCodeTypeKind.CLASS),
                        SourceCodeCorpusExpectation.relation("LegacyService", "LegacyPort", ParsedCodeRelationKind.IMPLEMENTS)
                )));
        cases.add(caseOf("java-17-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/java17",
                SourceLanguage.JAVA, "17", "", "", List.of("java", "modern"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("java", "17"),
                        SourceCodeCorpusExpectation.typeKind("Customer", ParsedCodeTypeKind.RECORD)
                )));
        cases.add(caseOf("java-21-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/java21",
                SourceLanguage.JAVA, "21", "", "", List.of("java", "modern", "sealed"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("java", "21"),
                        SourceCodeCorpusExpectation.typeKind("Payment", ParsedCodeTypeKind.INTERFACE),
                        SourceCodeCorpusExpectation.relation("CardPayment", "Payment", ParsedCodeRelationKind.IMPLEMENTS)
                )));
        cases.add(caseOf("typescript-4.9-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/ts49",
                SourceLanguage.TYPESCRIPT, "4.9.5", "", "", List.of("typescript", "legacy-modern-boundary"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("typescript", "4.9.5"),
                        SourceCodeCorpusExpectation.typeKind("CatalogPort", ParsedCodeTypeKind.INTERFACE),
                        SourceCodeCorpusExpectation.typeKind("CatalogService", ParsedCodeTypeKind.CLASS),
                        SourceCodeCorpusExpectation.relation("CatalogService", "CatalogPort", ParsedCodeRelationKind.IMPLEMENTS)
                )));
        cases.add(caseOf("typescript-5.8-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/ts58",
                SourceLanguage.TYPESCRIPT, "5.8.3", "", "", List.of("typescript", "modern"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("typescript", "5.8.3"),
                        SourceCodeCorpusExpectation.typeKind("OrderPort", ParsedCodeTypeKind.INTERFACE),
                        SourceCodeCorpusExpectation.typeKind("OrderService", ParsedCodeTypeKind.CLASS),
                        SourceCodeCorpusExpectation.relationAny("OrderService", "OrderPort")
                )));
        cases.add(caseOf("python-3.10-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/py310",
                SourceLanguage.PYTHON, ">=3.10,<3.11", "", "", List.of("python", "dataclass"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("python", "3.10.14"),
                        SourceCodeCorpusExpectation.typePresent("Customer"),
                        SourceCodeCorpusExpectation.typePresent("CustomerService"),
                        SourceCodeCorpusExpectation.relationAny("CustomerService", "Customer")
                )));
        cases.add(caseOf("python-3.12-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/py312",
                SourceLanguage.PYTHON, ">=3.12,<3.13", "", "", List.of("python", "protocol", "typing"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("python", "3.12.10"),
                        SourceCodeCorpusExpectation.typeKind("Repository", ParsedCodeTypeKind.INTERFACE),
                        SourceCodeCorpusExpectation.typePresent("Order")
                )));
        cases.add(caseOf("python-3.13-core", SourceCodeCorpusAxis.LANGUAGE_VERSION, "language/py313",
                SourceLanguage.PYTHON, ">=3.13,<3.14", "", "", List.of("python", "pep695"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("python", "3.13.5"),
                        SourceCodeCorpusExpectation.typeKind("Page", ParsedCodeTypeKind.TYPE_ALIAS),
                        SourceCodeCorpusExpectation.typePresent("Invoice"),
                        SourceCodeCorpusExpectation.warningAbsent("parámetro genérico local")
                )));
    }

    private static void addFrameworkCases(List<SourceCodeCorpusCase> cases) {
        cases.add(caseOf("spring-boot-2.7.18-java8", SourceCodeCorpusAxis.FRAMEWORK, "framework/spring27",
                SourceLanguage.JAVA, "8", "spring-boot", "2.7.18", List.of("spring", "legacy"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("java", "8"),
                        SourceCodeCorpusExpectation.compatibilityVersion("spring-boot", "2.7.18"),
                        SourceCodeCorpusExpectation.stereotype("LegacyController", "spring:rest-controller"),
                        SourceCodeCorpusExpectation.frameworkFacet("LegacyController", "spring", "rest-controller")
                )));
        cases.add(caseOf("spring-boot-3.2.2-java17", SourceCodeCorpusAxis.FRAMEWORK, "framework/spring32",
                SourceLanguage.JAVA, "17", "spring-boot", "3.2.2", List.of("spring", "modern"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("java", "17"),
                        SourceCodeCorpusExpectation.compatibilityVersion("spring-boot", "3.2.2"),
                        SourceCodeCorpusExpectation.stereotype("ModernService", "spring:service")
                )));
        cases.add(caseOf("angular-17.3-typescript-5.4", SourceCodeCorpusAxis.FRAMEWORK, "framework/angular17",
                SourceLanguage.TYPESCRIPT, "5.4.5", "angular", "17.3.12", List.of("angular", "typescript"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("typescript", "5.4.5"),
                        SourceCodeCorpusExpectation.compatibilityVersion("angular", "17.3.12"),
                        SourceCodeCorpusExpectation.stereotype("OrdersComponent", "component"),
                        SourceCodeCorpusExpectation.metadata("OrdersComponent", ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID,
                                "angular-core-v1")
                )));
        cases.add(caseOf("angular-20.2-typescript-5.8", SourceCodeCorpusAxis.FRAMEWORK, "framework/angular20",
                SourceLanguage.TYPESCRIPT, "5.8.3", "angular", "20.2.4", List.of("angular", "typescript", "modern"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("typescript", "5.8.3"),
                        SourceCodeCorpusExpectation.compatibilityVersion("angular", "20.2.4"),
                        SourceCodeCorpusExpectation.stereotype("PaymentsService", "injectable")
                )));
        cases.add(caseOf("django-5.2-python-3.12", SourceCodeCorpusAxis.FRAMEWORK, "framework/django52",
                SourceLanguage.PYTHON, ">=3.12", "django", "5.2.3", List.of("django", "orm"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("python", "3.12.10"),
                        SourceCodeCorpusExpectation.compatibilityVersion("django", "5.2.3"),
                        SourceCodeCorpusExpectation.stereotype("Customer", "django:model"),
                        SourceCodeCorpusExpectation.stereotype("Order", "django:model"),
                        SourceCodeCorpusExpectation.relationAny("Order", "Customer")
                )));
        cases.add(caseOf("fastapi-0.120-python-3.12", SourceCodeCorpusAxis.FRAMEWORK, "framework/fastapi0120",
                SourceLanguage.PYTHON, ">=3.12", "fastapi", "0.120.0", List.of("fastapi", "http"), List.of(
                        SourceCodeCorpusExpectation.compatibilityVersion("python", "3.12.10"),
                        SourceCodeCorpusExpectation.compatibilityVersion("fastapi", "0.120.0"),
                        SourceCodeCorpusExpectation.stereotype("routesModule", "fastapi"),
                        SourceCodeCorpusExpectation.metadata("routesModule", ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID,
                                "fastapi-http-v1")
                )));
    }

    private static void addSemanticParityCases(List<SourceCodeCorpusCase> cases) {
        List<SourceCodeCorpusExpectation> java = List.of(
                SourceCodeCorpusExpectation.typePresent("Order"),
                SourceCodeCorpusExpectation.typeKind("OrderRepository", ParsedCodeTypeKind.INTERFACE),
                SourceCodeCorpusExpectation.typePresent("OrderService"),
                SourceCodeCorpusExpectation.relationAny("OrderService", "OrderRepository"),
                SourceCodeCorpusExpectation.relationAny("OrderService", "Order")
        );
        List<SourceCodeCorpusExpectation> typescript = List.of(
                SourceCodeCorpusExpectation.typePresent("Order"),
                SourceCodeCorpusExpectation.typeKind("OrderRepository", ParsedCodeTypeKind.INTERFACE),
                SourceCodeCorpusExpectation.typePresent("OrderService"),
                SourceCodeCorpusExpectation.relationAny("OrderService", "OrderRepository"),
                SourceCodeCorpusExpectation.relationAny("OrderService", "Order")
        );
        List<SourceCodeCorpusExpectation> python = List.of(
                SourceCodeCorpusExpectation.typePresent("Order"),
                SourceCodeCorpusExpectation.typeKind("OrderRepository", ParsedCodeTypeKind.INTERFACE),
                SourceCodeCorpusExpectation.typePresent("OrderService"),
                SourceCodeCorpusExpectation.relationAny("OrderService", "OrderRepository"),
                SourceCodeCorpusExpectation.relationAny("OrderService", "Order")
        );
        cases.add(caseOf("parity-order-service-java", SourceCodeCorpusAxis.SEMANTIC_PARITY, "parity/java",
                SourceLanguage.JAVA, "21", "", "", List.of("parity", "order-service"), java));
        cases.add(caseOf("parity-order-service-typescript", SourceCodeCorpusAxis.SEMANTIC_PARITY, "parity/typescript",
                SourceLanguage.TYPESCRIPT, "5.8.3", "", "", List.of("parity", "order-service"), typescript));
        cases.add(caseOf("parity-order-service-python", SourceCodeCorpusAxis.SEMANTIC_PARITY, "parity/python",
                SourceLanguage.PYTHON, ">=3.12", "", "", List.of("parity", "order-service"), python));
    }

    private static SourceCodeCorpusCase caseOf(String id, SourceCodeCorpusAxis axis, String fixture,
                                               SourceLanguage language, String languageVersion,
                                               String frameworkId, String frameworkVersion,
                                               List<String> tags,
                                               List<SourceCodeCorpusExpectation> expectations) {
        return new SourceCodeCorpusCase(id, axis, FIXTURE_BASE + "/" + fixture, language, languageVersion,
                frameworkId, frameworkVersion, tags, expectations);
    }
}
