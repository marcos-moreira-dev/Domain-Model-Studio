package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ExecutableSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRuntime;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSemanticPluginBindings;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonSemanticPluginBindings;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSemanticPluginBindings;
import java.util.ArrayList;
import java.util.List;

/** Construye el runtime real: descriptores auditables + implementaciones ejecutables. */
public final class DefaultExecutableSemanticPluginRuntimeFactory {
    public SemanticPluginRuntime create() {
        List<ExecutableSemanticPlugin> plugins = new ArrayList<>();
        plugins.addAll(JavaSemanticPluginBindings.create());
        plugins.addAll(TypeScriptSemanticPluginBindings.create());
        plugins.addAll(PythonSemanticPluginBindings.create());
        return new SemanticPluginRuntime(new DefaultSemanticPluginRegistryFactory().create(), List.copyOf(plugins));
    }
}
