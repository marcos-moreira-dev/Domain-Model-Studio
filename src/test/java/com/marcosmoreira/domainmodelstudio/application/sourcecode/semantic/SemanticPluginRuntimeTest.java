package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaAstSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultExecutableSemanticPluginRuntimeFactory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.ParsedCodeProjectSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptTypeSemanticPlugin;
import java.util.List;
import org.junit.jupiter.api.Test;

class SemanticPluginRuntimeTest {

    @Test
    void defaultRuntimeShouldBindEveryDeclaredPluginToOneExecutablePhase() {
        SemanticPluginRuntime runtime = new DefaultExecutableSemanticPluginRuntimeFactory().create();

        assertEquals(runtime.registry().plugins().size(), runtime.executables().size());
        assertEquals(3, runtime.plugins(JavaAstSemanticPlugin.class, SourceLanguage.JAVA).size());
        assertEquals(1, runtime.plugins(TypeScriptTypeSemanticPlugin.class, SourceLanguage.TYPESCRIPT).size());
        assertEquals(2, runtime.plugins(ParsedCodeProjectSemanticPlugin.class, SourceLanguage.PYTHON).size());
        assertTrue(runtime.executables().stream().allMatch(plugin -> runtime.descriptor(plugin.pluginId()).isPresent()));
    }

    @Test
    void runtimeShouldFailFastForOrphanExecutableBinding() {
        SemanticPluginRegistry registry = new DefaultExecutableSemanticPluginRuntimeFactory().create().registry();
        ExecutableSemanticPlugin orphan = new ExecutableSemanticPlugin() {
            @Override public String pluginId() { return "orphan-plugin"; }
            @Override public SourceLanguage language() { return SourceLanguage.JAVA; }
            @Override public SemanticPluginExecutionPhase phase() { return SemanticPluginExecutionPhase.JAVA_AST_EXTRACTION; }
        };

        assertThrows(IllegalStateException.class, () -> new SemanticPluginRuntime(registry, List.of(orphan)));
    }
}
