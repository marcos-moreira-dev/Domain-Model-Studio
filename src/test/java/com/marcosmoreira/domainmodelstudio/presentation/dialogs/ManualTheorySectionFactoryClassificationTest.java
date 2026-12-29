package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.theory.DefaultTheoryCatalog;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryTopic;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryTopicId;
import org.junit.jupiter.api.Test;

class ManualTheorySectionFactoryClassificationTest {

    private final DefaultTheoryCatalog catalog = new DefaultTheoryCatalog();

    @Test
    void standardTopicShowsCategoryAndItsReference() {
        TheoryTopic topic = catalog.findById(TheoryTopicId.UML_USE_CASE).orElseThrow();
        ManualSection section = ManualTheorySectionFactory.fromTheoryTopic(topic.title(), "resumen", topic);

        ManualBlock first = section.blocks().get(0);
        assertEquals("Clasificación", first.title());
        assertTrue(first.lines().get(0).contains("Estándar"));
        assertTrue(first.lines().get(0).contains("OMG UML 2.5.1"));
    }

    @Test
    void proprietaryTopicShowsOwnCategoryWithoutReference() {
        TheoryTopic topic = catalog.findById(TheoryTopicId.FREE_GRAPH).orElseThrow();
        ManualSection section = ManualTheorySectionFactory.fromTheoryTopic(topic.title(), "resumen", topic);

        ManualBlock first = section.blocks().get(0);
        assertEquals("Clasificación", first.title());
        assertEquals("Propio de DMS", first.lines().get(0));
    }
}
