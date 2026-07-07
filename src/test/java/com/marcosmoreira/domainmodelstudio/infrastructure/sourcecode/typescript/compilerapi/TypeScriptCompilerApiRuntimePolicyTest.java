package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptCompilerApiRuntimePolicyTest {
    @TempDir
    Path tempDir;

    @Test
    void projectLocalCompilerShouldRemainOptInByDefault() {
        assertFalse(TypeScriptCompilerApiRuntimePolicy.defaults().allowProjectLocalCompiler());
    }


    @Test
    void invalidProjectLocalOptInShouldRemainDisabled() {
        String old = System.getProperty("dms.typescript.allowProjectLocalCompiler");
        try {
            System.setProperty("dms.typescript.allowProjectLocalCompiler", "maybe");
            assertFalse(TypeScriptCompilerApiRuntimePolicy.fromSystem().allowProjectLocalCompiler());
        } finally {
            restore("dms.typescript.allowProjectLocalCompiler", old);
        }
    }

    @Test
    void managedModuleShouldProduceManagedAuditableRuntime() throws Exception {
        Assumptions.assumeTrue(nodeAvailable(), "Este test requiere Node.js.");
        Path compiler = Files.writeString(tempDir.resolve("typescript-managed.cjs"),
                "module.exports={version:'5.8.3'};\n");
        String oldModule = System.getProperty("dms.typescript.managed.module");
        String oldNode = System.getProperty("dms.typescript.managed.nodeExecutable");
        try {
            System.setProperty("dms.typescript.managed.module", compiler.toString());
            System.setProperty("dms.typescript.managed.nodeExecutable", "node");

            var runtime = new DefaultTypeScriptCompilerApiRuntimeLocator(
                    TypeScriptCompilerApiRuntimePolicy.defaults()).locate(tempDir).orElseThrow();

            assertEquals(TypeScriptCompilerApiRuntimeOrigin.MANAGED_CONFIGURATION, runtime.origin());
            assertEquals(TypeScriptCompilerApiRuntimeTrust.MANAGED, runtime.trust());
            assertEquals("5.8.3", runtime.compilerVersion());
            assertTrue(runtime.executionAllowed());
        } finally {
            restore("dms.typescript.managed.module", oldModule);
            restore("dms.typescript.managed.nodeExecutable", oldNode);
        }
    }

    private static boolean nodeAvailable() {
        try {
            Process process = new ProcessBuilder("node", "--version").start();
            return process.waitFor() == 0;
        } catch (Exception exception) {
            return false;
        }
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
