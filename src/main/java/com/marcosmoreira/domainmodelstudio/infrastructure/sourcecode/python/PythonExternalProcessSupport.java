package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Utilidades acotadas para ejecutar Python sin shell y sin heredar hooks del proyecto. */
final class PythonExternalProcessSupport {
    private PythonExternalProcessSupport() {
    }

    static void sanitizeEnvironment(Map<String, String> environment) {
        if (environment == null) return;
        environment.remove("PYTHONPATH");
        environment.remove("PYTHONHOME");
        environment.remove("PYTHONSTARTUP");
        environment.remove("PYTHONINSPECT");
        environment.remove("PYTHONBREAKPOINT");
        environment.keySet().removeIf(key -> key != null && key.startsWith("PYTHONWARN"));
        environment.put("PYTHONNOUSERSITE", "1");
        environment.put("PYTHONDONTWRITEBYTECODE", "1");
        environment.put("PYTHONUNBUFFERED", "1");
        environment.put("PYTHONHASHSEED", "0");
        environment.put("NO_COLOR", "1");
    }

    static byte[] readBounded(
            InputStream input,
            long maxBytes,
            PythonEngineFailureReason reason,
            Runnable onLimit
    ) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream((int) Math.min(maxBytes, 64 * 1024L));
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) >= 0) {
            if (read == 0) continue;
            total += read;
            if (total > maxBytes) {
                if (onLimit != null) onLimit.run();
                throw new PythonEngineExecutionException(reason, "La salida del worker Python superó el límite configurado.");
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    static void terminate(Process process, boolean descendants) {
        if (process == null) return;
        ProcessHandle handle = process.toHandle();
        if (descendants) {
            List<ProcessHandle> children = new ArrayList<>(handle.descendants().toList());
            for (int index = children.size() - 1; index >= 0; index--) {
                destroy(children.get(index));
            }
        }
        destroy(handle);
        awaitExit(process, Duration.ofMillis(800));
        if (process.isAlive()) {
            if (descendants) handle.descendants().forEach(PythonExternalProcessSupport::destroyForcibly);
            destroyForcibly(handle);
            awaitExit(process, Duration.ofMillis(800));
        }
    }

    private static void destroy(ProcessHandle handle) {
        if (handle != null && handle.isAlive()) handle.destroy();
    }

    private static void destroyForcibly(ProcessHandle handle) {
        if (handle != null && handle.isAlive()) handle.destroyForcibly();
    }

    private static void awaitExit(Process process, Duration timeout) {
        try {
            process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
