package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import java.util.List;
import org.junit.jupiter.api.Test;

class ToolbarActionHelpFormatterTest {

    @Test
    void describesSequenceToolbarActions() {
        List<String> lines = new ToolbarActionHelpFormatter().describeToolbar(DiagramTypeId.UML_SEQUENCE);

        assertFalse(lines.isEmpty(), "La ayuda de toolbar no debe quedar vacía.");
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("Participante")),
                "Debe enumerar el botón Participante.");
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("Mensaje")),
                "Debe enumerar el botón Mensaje.");
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("Validar")),
                "Debe enumerar el botón Validar.");
    }
}
