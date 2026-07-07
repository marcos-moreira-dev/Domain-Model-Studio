package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyEvidenceKind;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Heurística conservadora: solo eleva riesgo por nombre estructural o uso decorador/anotación observable. */
final class SourceTechnologyStructuralRiskHeuristic {
    private static final List<String> STRUCTURAL_TOKENS = List.of(
            "orm", "persistence", "hibernate", "entity", "schema", "model", "mapper",
            "inject", "framework", "decorator", "annotation", "django", "sqlalchemy",
            "pydantic", "fastapi", "typeorm", "sequelize", "prisma", "mikro", "lombok", "jpa");
    private static final int MAX_FILES = 240;
    private static final long MAX_BYTES = 256 * 1024L;

    Optional<SourceTechnologyEvidence> structuralSignal(
            String technologyId,
            SourceLanguage language,
            List<SourceFileCandidate> files
    ) {
        String id = normalize(technologyId);
        if (STRUCTURAL_TOKENS.stream().anyMatch(id::contains)) {
            return Optional.of(new SourceTechnologyEvidence(
                    SourceTechnologyEvidenceKind.STRUCTURAL_SIGNAL,
                    "dependency:" + technologyId,
                    "El identificador contiene una señal asociada a DSL/modelado estructural."));
        }
        int inspected = 0;
        for (SourceFileCandidate file : files == null ? List.<SourceFileCandidate>of() : files) {
            if (inspected++ >= MAX_FILES) break;
            try {
                if (Files.size(file.absolutePath()) > MAX_BYTES) continue;
                String source = Files.readString(file.absolutePath());
                if (usesStructuralSyntax(source, technologyId, language)) {
                    return Optional.of(new SourceTechnologyEvidence(
                            SourceTechnologyEvidenceKind.STRUCTURAL_SIGNAL,
                            file.relativePath().toString(),
                            "La dependencia participa en decoradores/anotaciones observables; su semántica propia puede afectar el UML."));
                }
            } catch (IOException ignored) {
                // El inventario reporta IO por otra vía; una señal no encontrada no se inventa.
            }
        }
        return Optional.empty();
    }

    private static boolean usesStructuralSyntax(String source, String technologyId, SourceLanguage language) {
        return switch (language == null ? SourceLanguage.UNKNOWN : language) {
            case TYPESCRIPT -> typescriptDecoratorUse(source, technologyId);
            case JAVA -> javaAnnotationUse(source, technologyId);
            case PYTHON -> pythonDecoratorUse(source, technologyId);
            case UNKNOWN -> false;
        };
    }

    private static boolean typescriptDecoratorUse(String source, String technologyId) {
        Pattern named = Pattern.compile("(?s)import\\s*\\{([^}]*)}\\s*from\\s*['\"]" + packageRegex(technologyId) + "(?:/[^'\"]*)?['\"]");
        Matcher matcher = named.matcher(source);
        while (matcher.find()) {
            for (String raw : matcher.group(1).split(",")) {
                String[] alias = raw.strip().split("\\s+as\\s+", 2);
                String local = alias.length == 2 ? alias[1].strip() : alias[0].strip();
                if (!local.isBlank() && Pattern.compile("@" + Pattern.quote(local) + "\\b").matcher(source).find()) return true;
            }
        }
        Pattern namespace = Pattern.compile("import\\s*\\*\\s*as\\s*(\\w+)\\s*from\\s*['\"]" + packageRegex(technologyId) + "(?:/[^'\"]*)?['\"]");
        Matcher ns = namespace.matcher(source);
        return ns.find() && Pattern.compile("@" + Pattern.quote(ns.group(1)) + "\\.\\w+").matcher(source).find();
    }

    private static boolean javaAnnotationUse(String source, String technologyId) {
        String group = technologyId.contains(":") ? technologyId.substring(0, technologyId.indexOf(':')) : technologyId;
        if (!group.contains(".")) return false;
        Pattern imported = Pattern.compile("import\\s+" + Pattern.quote(group) + "(?:\\.[\\w*]+)*\\.(\\w+)\\s*;");
        Matcher matcher = imported.matcher(source);
        while (matcher.find()) {
            if (Pattern.compile("@" + Pattern.quote(matcher.group(1)) + "\\b").matcher(source).find()) return true;
        }
        return false;
    }

    private static boolean pythonDecoratorUse(String source, String technologyId) {
        String module = normalize(technologyId).replace('-', '_').replace('.', '_');
        Pattern from = Pattern.compile("(?m)^\\s*from\\s+" + Pattern.quote(module) + "(?:\\.\\w+)*\\s+import\\s+([^\\n#]+)");
        Matcher matcher = from.matcher(source);
        while (matcher.find()) {
            for (String raw : matcher.group(1).split(",")) {
                String[] alias = raw.strip().split("\\s+as\\s+", 2);
                String local = alias.length == 2 ? alias[1].strip() : alias[0].strip();
                if (!local.isBlank() && Pattern.compile("(?m)^\\s*@" + Pattern.quote(local) + "\\b").matcher(source).find()) return true;
            }
        }
        Pattern direct = Pattern.compile("(?m)^\\s*import\\s+" + Pattern.quote(module) + "(?:\\s+as\\s+(\\w+))?");
        Matcher directMatcher = direct.matcher(source);
        if (!directMatcher.find()) return false;
        String local = directMatcher.group(1) == null ? module : directMatcher.group(1);
        return Pattern.compile("(?m)^\\s*@" + Pattern.quote(local) + "\\.\\w+").matcher(source).find();
    }

    private static String packageRegex(String technologyId) {
        return Pattern.quote(technologyId == null ? "" : technologyId.strip());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }
}
