package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Utilidades mínimas compartidas para ejecutar Node/npm sin shell y con límites. */
final class TypeScriptExternalProcessSupport {
    private TypeScriptExternalProcessSupport() {
    }

    static void sanitizeEnvironment(Map<String, String> environment) {
        if (environment == null) return;
        environment.remove("NODE_OPTIONS");
        environment.remove("NODE_PATH");
        environment.remove("NODE_REPL_HISTORY");
        environment.keySet().removeIf(key -> key != null && (
                key.startsWith("TS_NODE_")
                        || key.startsWith("NODE_DEBUG")
                        || key.equals("NODE_EXTRA_CA_CERTS")));
        environment.put("NO_COLOR", "1");
        environment.put("FORCE_COLOR", "0");
    }

    static byte[] readBounded(
            InputStream input,
            long maxBytes,
            TypeScriptCompilerApiFailureReason reason,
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
                throw new TypeScriptCompilerApiExecutionException(reason,
                        "La salida del proceso externo excedió el límite de " + maxBytes + " bytes.");
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    static void terminate(Process process, boolean descendants) {
        if (process == null) return;
        List<ProcessHandle> children = snapshotDescendants(process, descendants);
        try {
            destroyHandles(children, false);
            awaitExit(children, 250);
            if (process.isAlive()) process.destroy();
            if (process.isAlive()) process.waitFor(250, TimeUnit.MILLISECONDS);
            destroyHandles(children, true);
            if (process.isAlive()) process.destroyForcibly();
            awaitExit(children, 2000);
            if (process.isAlive()) process.waitFor(2000, TimeUnit.MILLISECONDS);
            // En Windows un descendiente tardío puede aparecer durante la terminación del padre.
            List<ProcessHandle> lateChildren = snapshotDescendants(process, descendants);
            destroyHandles(lateChildren, true);
            awaitExit(lateChildren, 1000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            destroyHandles(children, true);
            if (process.isAlive()) process.destroyForcibly();
        } finally {
            closeProcessStreams(process);
        }
    }

    private static List<ProcessHandle> snapshotDescendants(Process process, boolean descendants) {
        if (!descendants) return List.of();
        try {
            return new ArrayList<>(process.toHandle().descendants().toList());
        } catch (RuntimeException ignored) {
            return List.of();
        }
    }

    private static void destroyHandles(List<ProcessHandle> handles, boolean forcibly) {
        if (handles == null) return;
        for (int index = handles.size() - 1; index >= 0; index--) {
            ProcessHandle handle = handles.get(index);
            if (!handle.isAlive()) continue;
            try {
                if (forcibly) handle.destroyForcibly(); else handle.destroy();
            } catch (RuntimeException ignored) {
                // Best effort; el proceso principal sigue teniendo terminación obligatoria.
            }
        }
    }

    static void closeProcessStreams(Process process) {
        if (process == null) return;
        closeQuietly(process.getInputStream());
        closeQuietly(process.getErrorStream());
        closeQuietly(process.getOutputStream());
    }

    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) return;
        try {
            closeable.close();
        } catch (Exception ignored) {
            // Liberación best effort para evitar handles vivos en Windows.
        }
    }

    private static void awaitExit(List<ProcessHandle> handles, long timeoutMillis) {
        if (handles == null || handles.isEmpty()) return;
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        for (ProcessHandle handle : handles) {
            if (!handle.isAlive()) continue;
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) return;
            try {
                handle.onExit().get(remaining, TimeUnit.NANOSECONDS);
            } catch (Exception ignored) {
                // Se reintenta con destroyForcibly en la fase siguiente.
            }
        }
    }
}
