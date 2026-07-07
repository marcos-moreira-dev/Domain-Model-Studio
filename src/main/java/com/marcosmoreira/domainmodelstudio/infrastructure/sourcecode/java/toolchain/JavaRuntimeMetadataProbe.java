package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** Probe acotado de metadatos del runtime, separado del descubrimiento de candidatos. */
final class JavaRuntimeMetadataProbe {
    private static final Pattern VERSION_NUMBER = Pattern.compile("(?:1\\.)?(\\d+)(?:[._+-].*)?");

    private JavaRuntimeMetadataProbe() {}

    static Optional<Metadata> readReleaseFile(Path home) {
        Path release = home.resolve("release");
        if (!Files.isRegularFile(release)) return Optional.empty();
        try {
            Map<String, String> values = new LinkedHashMap<>();
            for (String line : Files.readAllLines(release, StandardCharsets.UTF_8)) {
                int equals = line.indexOf('=');
                if (equals <= 0) continue;
                values.put(line.substring(0, equals).strip(), unquote(line.substring(equals + 1).strip()));
            }
            String javaVersion = values.getOrDefault("JAVA_VERSION", "");
            Optional<VersionInfo> parsed = parseVersion(javaVersion);
            if (parsed.isEmpty()) return Optional.empty();
            String runtimeVersion = firstNonBlank(values.get("JAVA_RUNTIME_VERSION"), javaVersion);
            String runtimeName = firstNonBlank(values.get("JAVA_RUNTIME_NAME"), values.get("IMPLEMENTOR"));
            String vendor = firstNonBlank(values.get("IMPLEMENTOR"), values.get("JAVA_VENDOR"));
            String vendorVersion = firstNonBlank(values.get("IMPLEMENTOR_VERSION"), values.get("JAVA_VENDOR_VERSION"));
            String implementation = firstNonBlank(values.get("JVM_VARIANT"), values.get("JVM_NAME"));
            return Optional.of(new Metadata(parsed.get().feature(), javaVersion, runtimeVersion,
                    vendor, vendorVersion, runtimeName, implementation));
        } catch (IOException ignored) {
            return Optional.empty();
        }
    }

    static Optional<Metadata> probeJavaVersion(Path javaExecutable, Duration timeout) {
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(javaExecutable.toString(),
                    "-XshowSettings:properties", "-version").redirectErrorStream(true);
            sanitizeJavaEnvironment(builder.environment());
            process = builder.start();
            long timeoutMillis = timeout == null ? 3000L : Math.max(1L, timeout.toMillis());
            if (!process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return Optional.empty();
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            var versionMatcher = Pattern.compile("version\\s+\"([^\"]+)\"").matcher(output);
            String printedVersion = versionMatcher.find() ? versionMatcher.group(1) : "";
            Map<String, String> properties = parseJavaProperties(output);
            String javaVersion = firstNonBlank(properties.get("java.version"), printedVersion);
            Optional<VersionInfo> version = parseVersion(javaVersion);
            if (version.isEmpty()) return Optional.empty();
            String runtimeVersion = firstNonBlank(properties.get("java.runtime.version"), javaVersion);
            return Optional.of(new Metadata(version.get().feature(), javaVersion, runtimeVersion,
                    properties.getOrDefault("java.vendor", ""),
                    properties.getOrDefault("java.vendor.version", ""),
                    properties.getOrDefault("java.runtime.name", ""),
                    properties.getOrDefault("java.vm.name", "")));
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }

    private static Map<String, String> parseJavaProperties(String output) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String line : output.split("\\R")) {
            String stripped = line.strip();
            int equals = stripped.indexOf(" = ");
            if (equals <= 0) continue;
            result.put(stripped.substring(0, equals).strip(), stripped.substring(equals + 3).strip());
        }
        return result;
    }

    private static Optional<VersionInfo> parseVersion(String raw) {
        if (raw == null) return Optional.empty();
        String normalized = raw.strip();
        var matcher = VERSION_NUMBER.matcher(normalized);
        if (!matcher.matches()) {
            int cut = normalized.indexOf('-');
            if (cut > 0) matcher = VERSION_NUMBER.matcher(normalized.substring(0, cut));
        }
        if (!matcher.matches()) {
            String[] parts = normalized.split("[._+-]");
            if (parts.length == 0) return Optional.empty();
            try {
                int feature = Integer.parseInt(parts[0].equals("1") && parts.length > 1 ? parts[1] : parts[0]);
                return Optional.of(new VersionInfo(feature));
            } catch (NumberFormatException exception) {
                return Optional.empty();
            }
        }
        try {
            return Optional.of(new VersionInfo(Integer.parseInt(matcher.group(1))));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }

    private static String unquote(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.length() >= 2 && normalized.startsWith("\"") && normalized.endsWith("\"")) {
            return normalized.substring(1, normalized.length() - 1);
        }
        return normalized;
    }

    private static void sanitizeJavaEnvironment(Map<String, String> environment) {
        environment.remove("JAVA_TOOL_OPTIONS");
        environment.remove("_JAVA_OPTIONS");
        environment.remove("JDK_JAVA_OPTIONS");
        environment.remove("CLASSPATH");
    }

    record Metadata(int feature, String javaVersion, String runtimeVersion,
                    String vendor, String vendorVersion, String runtimeName, String implementation) {}
    private record VersionInfo(int feature) {}
}
