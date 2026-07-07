package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

/** IDs canónicos iniciales. El catálogo sigue aceptando tecnologías externas creadas por plugins. */
public final class SourceCompatibilityTechnologies {
    public static final CompatibilityTechnology JAVA = language("java", "Java", SourceLanguage.JAVA);
    public static final CompatibilityTechnology TYPESCRIPT = language("typescript", "TypeScript", SourceLanguage.TYPESCRIPT);
    public static final CompatibilityTechnology PYTHON = language("python", "Python", SourceLanguage.PYTHON);

    public static final CompatibilityTechnology SPRING_BOOT = framework("spring-boot", "Spring Boot", SourceLanguage.JAVA);
    public static final CompatibilityTechnology LOMBOK = library("lombok", "Lombok", SourceLanguage.JAVA);
    public static final CompatibilityTechnology JPA = framework("jpa", "JPA / Jakarta Persistence", SourceLanguage.JAVA);
    public static final CompatibilityTechnology ANGULAR = framework("angular", "Angular", SourceLanguage.TYPESCRIPT);
    public static final CompatibilityTechnology RXJS = library("rxjs", "RxJS", SourceLanguage.TYPESCRIPT);
    public static final CompatibilityTechnology PYDANTIC = framework("pydantic", "Pydantic", SourceLanguage.PYTHON);
    public static final CompatibilityTechnology FASTAPI = framework("fastapi", "FastAPI", SourceLanguage.PYTHON);
    public static final CompatibilityTechnology DJANGO = framework("django", "Django", SourceLanguage.PYTHON);
    public static final CompatibilityTechnology SQLALCHEMY = framework("sqlalchemy", "SQLAlchemy", SourceLanguage.PYTHON);

    private SourceCompatibilityTechnologies() {
    }

    private static CompatibilityTechnology language(String id, String name, SourceLanguage language) {
        return new CompatibilityTechnology(id, name, CompatibilityTechnologyKind.LANGUAGE, language);
    }

    private static CompatibilityTechnology framework(String id, String name, SourceLanguage language) {
        return new CompatibilityTechnology(id, name, CompatibilityTechnologyKind.FRAMEWORK, language);
    }

    private static CompatibilityTechnology library(String id, String name, SourceLanguage language) {
        return new CompatibilityTechnology(id, name, CompatibilityTechnologyKind.LIBRARY, language);
    }
}
