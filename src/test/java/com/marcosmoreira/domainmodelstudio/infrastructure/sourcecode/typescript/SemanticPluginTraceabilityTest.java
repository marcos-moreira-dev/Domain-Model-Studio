package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SemanticPluginTraceabilityTest {

    @Test
    void angularFacetShouldCarryStablePluginIdentityAndVersion() {
        var result = TypeScriptAngularSemanticEnricher.enrich(
                List.of(new ParsedCodeAnnotation("Component", Map.of("selector", "app-demo"),
                        "@Component({selector: 'app-demo'})", ParsedCodeSourceSpan.none())),
                List.of(new ParsedCodeImport("Component", "@angular/core.Component", "", false, false,
                        ParsedCodeSourceSpan.none())),
                ParsedCodeConfidence.HIGH);

        var facet = result.facets().getFirst();
        assertEquals(SemanticPluginIds.ANGULAR_CORE,
                facet.attributes().get(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID));
        assertEquals(SemanticPluginIds.VERSION_1,
                facet.attributes().get(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION));
    }
}
