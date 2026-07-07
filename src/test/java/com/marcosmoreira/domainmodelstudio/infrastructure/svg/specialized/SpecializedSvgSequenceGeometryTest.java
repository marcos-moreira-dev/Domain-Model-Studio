package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.visual.SequenceTimelineLayoutPolicy;
import org.junit.jupiter.api.Test;

final class SpecializedSvgSequenceGeometryTest {

    @Test
    void svgSequenceRowsKeepTheProfessionalTimelineGap() {
        double first = SpecializedSvgSequenceGeometry.messageY(0);
        double second = SpecializedSvgSequenceGeometry.messageY(1);
        double third = SpecializedSvgSequenceGeometry.messageY(2);

        assertEquals(SpecializedSvgConstants.SEQUENCE_MESSAGE_ROW_GAP, second - first);
        assertEquals(SpecializedSvgConstants.SEQUENCE_MESSAGE_ROW_GAP, third - second);
        assertTrue(second - first >= 100.0,
                "el SVG de secuencia no debe volver al layout compacto que aplastaba todos los mensajes");
    }

    @Test
    void exportedFragmentUsesCanvasTimelineOffsetInsteadOfGenericDocumentOffset() {
        double canvasFragmentY = SequenceTimelineLayoutPolicy.MESSAGE_START_Y - 34.0;
        double exportedFragmentY = SpecializedSvgSequenceGeometry.contentYFromLayout(canvasFragmentY);

        assertEquals(SpecializedSvgConstants.SEQUENCE_MESSAGE_START_Y - 34.0, exportedFragmentY);
    }

    @Test
    void longLabelsWrapInsteadOfBeingShortenedToOneTinyRow() {
        var wrapped = SpecializedSvgSequenceGeometry.wrapMessageLabel(
                "3. valida estado del usuario y consulta permisos antes de confirmar sesión autorizada");

        assertTrue(wrapped.lines().size() >= 2);
        assertTrue(wrapped.width() >= 300.0);
        assertTrue(wrapped.height() > 22.0);
    }

    @Test
    void returnAndAsyncDetectionUnderstandsSpanishLabels() {
        assertTrue(SpecializedSvgSequenceGeometry.returnMessage("Respuesta", "devuelve datos de identidad"));
        assertTrue(SpecializedSvgSequenceGeometry.asyncMessage("Mensaje asíncrono", "notificación de evento"));
    }
}
