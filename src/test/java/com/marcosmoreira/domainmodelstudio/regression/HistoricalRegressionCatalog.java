package com.marcosmoreira.domainmodelstudio.regression;

import java.nio.file.Path;
import java.util.List;

/**
 * Registro finito de regresiones históricas críticas del motor código → modelo neutral → UML.
 *
 * <p>No es telemetría productiva ni un backlog abierto. Cada entrada representa una regresión
 * cerrada y debe apuntar a una prueba fuente testigo.</p>
 */
final class HistoricalRegressionCatalog {
    private HistoricalRegressionCatalog() {
    }

    static List<HistoricalRegressionCase> closedCases() {
        return List.of(
                regression("REG-GOLDEN-001", "Drift del golden full-stack respecto del pipeline vigente", 48,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/regression/Tanda038GoldenSnapshotsTest.java"),
                regression("REG-SNAPSHOT-002", "Fuga de rutas absolutas en snapshots UML", 48,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/regression/Tanda048HistoricalRegressionClosureTest.java"),
                regression("REG-PY-003", "Import relativo Python clasificado prematuramente como externo", 38,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/Tanda038PythonCorrectnessRegressionTest.java"),
                regression("REG-PY-004", "Protocol[T] clasificado como clase concreta", 38,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/Tanda038PythonCorrectnessRegressionTest.java"),
                regression("REG-PY-005", "Parámetro local PEP 695 promovido a relación fantasma", 38,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/Tanda038PythonCorrectnessRegressionTest.java"),
                regression("REG-ROOT-006", "Roots profundos de monorepo absorbidos por agregadores", 40,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/regression/Tanda040DeepMonorepoCompatibilityRegressionTest.java"),
                regression("REG-RENDER-007", "Vista persistida vacía abre lienzo blanco con clases válidas", 41,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/Tanda041MultiProjectBlankCanvasRegressionTest.java"),
                regression("REG-HTTP-008", "Rutas parametrizadas distintas producen falso match cross-stack", 45,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/Tanda045PythonHttpCrossStackIntegrationTest.java"),
                regression("REG-PY-009", "Python 3.13.x rechazado por máximo declarado 3.13", 46,
                        "src/test/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/python/Tanda046PythonPatchRangeRegressionTest.java")
        );
    }

    private static HistoricalRegressionCase regression(String id, String title, int tanda, String witness) {
        return new HistoricalRegressionCase(id, title, tanda, Path.of(witness));
    }
}
