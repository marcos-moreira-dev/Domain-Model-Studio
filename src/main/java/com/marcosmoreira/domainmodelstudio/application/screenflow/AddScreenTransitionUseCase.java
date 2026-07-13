package com.marcosmoreira.domainmodelstudio.application.screenflow;

import com.marcosmoreira.domainmodelstudio.domain.screenflow.ScreenFlowDocument;
import com.marcosmoreira.domainmodelstudio.domain.screenflow.ScreenTransition;
import com.marcosmoreira.domainmodelstudio.domain.screenflow.ScreenTransitionKind;

/** Caso de uso para conectar dos pantallas del flujo administrativo. */
public final class AddScreenTransitionUseCase {

    public ScreenFlowDocument add(ScreenFlowDocument document, String sourceScreenId, String targetScreenId) {
        if (document == null) throw new IllegalArgumentException("No hay flujo de pantallas abierto.");
        String source = sourceScreenId == null ? "" : sourceScreenId.strip();
        String target = targetScreenId == null ? "" : targetScreenId.strip();
        if (source.isBlank() || target.isBlank()) throw new IllegalArgumentException("Selecciona pantalla origen y destino.");
        document.screenById(source).orElseThrow(() -> new IllegalArgumentException("No existe la pantalla origen: " + source));
        document.screenById(target).orElseThrow(() -> new IllegalArgumentException("No existe la pantalla destino: " + target));
        if (source.equals(target)) throw new IllegalArgumentException("La transición debe conectar dos pantallas diferentes.");
        ScreenTransition transition = new ScreenTransition(
                document.nextTransitionId(),
                source,
                target,
                ScreenTransitionKind.NAVIGATES,
                "",
                "",
                "");

        return document.withTransition(transition);
    }
}
