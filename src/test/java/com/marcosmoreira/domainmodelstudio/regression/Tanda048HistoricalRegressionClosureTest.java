package com.marcosmoreira.domainmodelstudio.regression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda048HistoricalRegressionClosureTest {

    private static final Set<String> OFFICIAL_IDS = Set.of(
            "REG-GOLDEN-001",
            "REG-SNAPSHOT-002",
            "REG-PY-003",
            "REG-PY-004",
            "REG-PY-005",
            "REG-ROOT-006",
            "REG-RENDER-007",
            "REG-HTTP-008",
            "REG-PY-009");

    @Test
    void historicalBlockShouldBeFiniteUniqueAndNominal() {
        List<HistoricalRegressionCase> cases = HistoricalRegressionCatalog.closedCases();
        Set<String> ids = new LinkedHashSet<>();
        cases.forEach(item -> assertTrue(ids.add(item.id()), () -> "ID histórico duplicado: " + item.id()));

        assertEquals(OFFICIAL_IDS, ids);
        assertEquals(OFFICIAL_IDS.size(), cases.size());
    }

    @Test
    void everyClosedRegressionShouldHaveAnExistingWitnessSource() {
        HistoricalRegressionCatalog.closedCases().forEach(item ->
                assertTrue(Files.isRegularFile(item.witnessSource()),
                        () -> item.id() + " no tiene prueba testigo: " + item.witnessSource()));
    }

    @Test
    void umlGoldenSerializerShouldRedactAbsolutePathsWithoutDestroyingRelativePaths() {
        UmlClassNode unix = node("unix", "ruta absoluta: /home/marcos/repo/A.java; nombre completo: A", "");
        UmlClassNode windows = node("windows", "absolute path: C:/repo/B.java; qualified: B",
                "Source root path: C:/repo/backend | Framework: demo");
        UmlClassNode relative = node("relative", "ruta: src/C.java",
                "Source root path: src/backend | Framework: demo");
        UmlClassNode privateMacro = node("private-macro", "ruta: src/D.java",
                "Source root path: ${USER_HOME}/repo/backend | Framework: demo");
        UmlClassDiagramDocument document = new UmlClassDiagramDocument(
                "paths", "test", LocalDate.of(2026, 7, 5), List.of(),
                List.of(unix, windows, relative, privateMacro), List.of(), List.of(), "");

        String snapshot = SourceCodeGoldenSnapshot.uml(document);

        assertFalse(snapshot.contains("/home/marcos/repo"));
        assertFalse(snapshot.contains("C:/repo"));
        assertFalse(snapshot.contains("${USER_HOME}/repo"));
        assertTrue(snapshot.contains("ruta absoluta: <ABS>"));
        assertTrue(snapshot.contains("absolute path: <ABS>"));
        assertTrue(snapshot.contains("Source root path: <ABS>"));
        assertTrue(snapshot.contains("Source root path: src/backend"),
                "Una ruta relativa estable no debe ocultarse.");
    }

    private static UmlClassNode node(String id, String description, String notes) {
        return new UmlClassNode(id, "", id, "", UmlClassKind.CLASS, UmlVisibility.PUBLIC,
                "", description, List.of(), notes);
    }
}
