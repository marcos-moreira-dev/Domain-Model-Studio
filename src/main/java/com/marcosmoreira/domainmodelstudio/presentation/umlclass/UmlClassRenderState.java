package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlSourceImportRenderProfile;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.List;

/** Lectura mínima que necesita el render UML; desacopla canvas vivo y snapshot 073. */
interface UmlClassRenderState {
    UmlModuleGroup moduleById(String id);
    UmlClassNode classById(String id);
    List<UmlModuleGroup> modules();
    List<UmlClassNode> classesBeforeProjection();
    boolean effectivelyCollapsed(String moduleId);
    boolean manuallyCollapsed(String moduleId);
    boolean manuallyExpanded(String moduleId);
    UmlClassSemanticZoomLevel semanticLevel();
    UmlSourceImportRenderProfile renderProfile();
    UmlClassSourceSizeIndicatorSettings.Thresholds sourceSizeThresholds();
}
