package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TypeScriptCompilerApiExecutionPolicyTest {

    @Test
    void defaultsShouldBoundTimeMemoryFilesAndStreams() {
        var policy = TypeScriptCompilerApiExecutionPolicy.defaults();

        assertTrue(policy.timeout().toSeconds() > 0);
        assertTrue(policy.maxOldSpaceMb() >= 64);
        assertTrue(policy.maxFiles() > 0);
        assertTrue(policy.maxRequestBytes() > 0);
        assertTrue(policy.maxStdoutBytes() > policy.maxStderrBytes());
        assertTrue(policy.sanitizeEnvironment());
        assertTrue(policy.terminateDescendants());
    }

    @Test
    void invalidLimitsShouldFailFast() {
        assertThrows(IllegalArgumentException.class, () -> new TypeScriptCompilerApiExecutionPolicy(
                Duration.ZERO, 64, 1, 1024, 1024, 1024, true, true));
        assertThrows(IllegalArgumentException.class, () -> new TypeScriptCompilerApiExecutionPolicy(
                Duration.ofSeconds(1), 63, 1, 1024, 1024, 1024, true, true));
    }


    @Test
    void invalidBooleanOverrideShouldKeepSafeDefaultInsteadOfFailingOpen() {
        String old = System.getProperty("dms.typescript.analysis.sanitizeEnvironment");
        try {
            System.setProperty("dms.typescript.analysis.sanitizeEnvironment", "not-a-boolean");
            assertTrue(TypeScriptCompilerApiExecutionPolicy.fromSystem().sanitizeEnvironment());
        } finally {
            if (old == null) System.clearProperty("dms.typescript.analysis.sanitizeEnvironment");
            else System.setProperty("dms.typescript.analysis.sanitizeEnvironment", old);
        }
    }

    @Test
    void sanitizerShouldRemoveNodeInjectionVariablesWithoutClearingOrdinaryEnvironment() {
        Map<String, String> environment = new HashMap<>();
        environment.put("NODE_OPTIONS", "--require malicious.js");
        environment.put("NODE_PATH", "/tmp/injected");
        environment.put("TS_NODE_PROJECT", "evil.json");
        environment.put("PATH", "/usr/bin");

        TypeScriptExternalProcessSupport.sanitizeEnvironment(environment);

        assertFalse(environment.containsKey("NODE_OPTIONS"));
        assertFalse(environment.containsKey("NODE_PATH"));
        assertFalse(environment.containsKey("TS_NODE_PROJECT"));
        assertEquals("/usr/bin", environment.get("PATH"));
        assertEquals("1", environment.get("NO_COLOR"));
    }
}
