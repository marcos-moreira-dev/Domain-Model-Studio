package com.marcosmoreira.domainmodelstudio.application.umlclass;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPhaseReporter;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgressListener;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgressObserver;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportStage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import java.util.Objects;

/** Caso de uso que transforma un directorio de código en un diagrama UML Clases editable. */
public final class GenerateUmlClassDiagramFromSourceCodeUseCase {
    private final SourceCodeProjectParserUseCase parserUseCase;
    private final SourceCodeToUmlClassDiagramMapper mapper;
    private final UmlClassRenderPipelineAudit renderPipelineAudit = new UmlClassRenderPipelineAudit();

    public GenerateUmlClassDiagramFromSourceCodeUseCase(SourceCodeProjectParserUseCase parserUseCase,
                                                        SourceCodeToUmlClassDiagramMapper mapper) {
        this.parserUseCase = Objects.requireNonNull(parserUseCase, "parserUseCase");
        this.mapper = mapper == null ? new SourceCodeToUmlClassDiagramMapper() : mapper;
    }

    public UmlClassDiagramDocument generate(SourceCodeImportRequest request) {
        return generate(request, SourceCodeImportProgressListener.NONE);
    }

    public UmlClassDiagramDocument generate(
            SourceCodeImportRequest request,
            SourceCodeImportProgressListener progressListener
    ) {
        return generateDetailed(request, progressListener).document();
    }

    /** Conserva perfiles y decisiones de backend junto al documento UML final. */
    public SourceCodeUmlGenerationOutcome generateDetailed(SourceCodeImportRequest request) {
        return generateDetailed(request, SourceCodeImportProgressListener.NONE);
    }

    public SourceCodeUmlGenerationOutcome generateDetailed(
            SourceCodeImportRequest request,
            SourceCodeImportProgressListener progressListener
    ) {
        return generateDetailed(request, progressListener, SourceCodeImportProgressObserver.NONE);
    }

    public SourceCodeUmlGenerationOutcome generateDetailed(
            SourceCodeImportRequest request,
            SourceCodeImportProgressListener progressListener,
            SourceCodeImportProgressObserver progressObserver
    ) {
        SourceCodeImportProgressListener progress = progressListener == null
                ? SourceCodeImportProgressListener.NONE
                : progressListener;
        SourceCodeImportPhaseReporter reporter = SourceCodeImportPhaseReporter.start(progress, progressObserver);
        reporter.stage(SourceCodeImportStage.DISCOVERING_SOURCES,
                "Iniciando lectura de raíces con perfiles versionados cuando estén disponibles.");
        reporter.stage(SourceCodeImportStage.READING_MANIFEST,
                "Preparando manifiesto, perfiles y particiones incrementales.");
        reporter.stage(SourceCodeImportStage.ANALYZING_CODE,
                "Analizando archivos fuente con el backend compatible de cada raíz.");
        SourceCodeParseOutcome parseOutcome = parserUseCase.parseDetailed(request, reporter::progress);
        reporter.stage(SourceCodeImportStage.ENRICHING_NEUTRAL_MODEL,
                "Normalizando tipos, relaciones, evidencias y métricas del modelo neutral.");
        reporter.stage(SourceCodeImportStage.BUILDING_UML, "Construyendo documento UML Clases editable.");
        UmlClassDiagramDocument document = mapper.map(parseOutcome.project());
        renderPipelineAudit.requireMappingIntegrity(parseOutcome.project().types().size(), document);
        reporter.progress(summaryFor(document));
        return new SourceCodeUmlGenerationOutcome(document, parseOutcome);
    }

    private String summaryFor(UmlClassDiagramDocument document) {
        return document.classes().size() + " clases, "
                + document.modules().size() + " módulos, "
                + document.relations().size() + " relaciones y "
                + document.views().size() + " vistas internas.";
    }
}
