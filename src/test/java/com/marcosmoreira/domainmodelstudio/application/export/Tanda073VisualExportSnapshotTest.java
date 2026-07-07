package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlSourceImportRenderProfile;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.notation.NotationType;
import com.marcosmoreira.domainmodelstudio.domain.style.DiagramStyleSheet;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda073VisualExportSnapshotTest {

    @Test
    void snapshotFreezesProjectionCollectionsAndPreview() {
        List<UmlModuleGroup> mutableModules = new ArrayList<>();
        mutableModules.add(new UmlModuleGroup("m1", "Core", "com.acme.core", "", ""));
        UmlClassVisualExportPreview preview = new UmlClassVisualExportPreview(
                "Vista actual", 1920, 1080, 0, 1, 0, 0, 1920L * 1080L * 4L, "Lista");

        UmlClassVisualExportSnapshot snapshot = new UmlClassVisualExportSnapshot(
                "Proyecto", "Vista actual", UmlClassVisualExportMode.CURRENT_VIEW,
                UmlClassSemanticZoomLevel.OVERVIEW, UmlSourceImportRenderProfile.DETAILED, UmlClassVisualThresholds.defaults(), mutableModules, List.of(), List.of(), Set.of("m1"),
                DiagramStyleSheet.defaults(), DiagramLayout.empty(NotationType.CHEN), preview);

        mutableModules.clear();

        assertEquals(1, snapshot.modules().size());
        assertEquals(UmlSourceImportRenderProfile.DETAILED, snapshot.renderProfile());
        assertEquals(UmlClassVisualThresholds.DEFAULT_WARNING, snapshot.visualThresholds().sourceLineWarning());
        assertEquals("1920 × 1080 px", snapshot.preview().dimensionsLabel());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.modules().add(new UmlModuleGroup("m2", "X", "x", "", "")));
    }
}
