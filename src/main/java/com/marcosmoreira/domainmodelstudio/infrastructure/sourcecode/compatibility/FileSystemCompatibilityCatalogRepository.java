package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadSource;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogRepositoryPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogUpdateResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogUpdateStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogValidation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogValidator;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DefaultSourceCompatibilityCatalog;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Repositorio JSON con snapshot activo, backup y activación atómica bajo lock de proceso. */
public final class FileSystemCompatibilityCatalogRepository implements CompatibilityCatalogRepositoryPort {
    public static final String ACTIVE_FILE = "source-compatibility-catalog.json";
    public static final String BACKUP_FILE = "source-compatibility-catalog.backup.json";

    private final Path directory;
    private final Path activeFile;
    private final Path backupFile;
    private final Path lockFile;
    private final Supplier<CompatibilityCatalog> fallbackSupplier;
    private final CompatibilityCatalogJsonCodec codec;
    private final CompatibilityCatalogValidator validator;

    public FileSystemCompatibilityCatalogRepository(Path directory) {
        this(directory, DefaultSourceCompatibilityCatalog::create);
    }

    public FileSystemCompatibilityCatalogRepository(
            Path directory,
            Supplier<CompatibilityCatalog> fallbackSupplier
    ) {
        this(directory, fallbackSupplier, new CompatibilityCatalogJsonCodec(), new CompatibilityCatalogValidator());
    }

    FileSystemCompatibilityCatalogRepository(
            Path directory,
            Supplier<CompatibilityCatalog> fallbackSupplier,
            CompatibilityCatalogJsonCodec codec,
            CompatibilityCatalogValidator validator
    ) {
        if (directory == null || fallbackSupplier == null || codec == null || validator == null) {
            throw new IllegalArgumentException("Directorio, fallback, codec y validador son obligatorios.");
        }
        this.directory = directory.toAbsolutePath().normalize();
        this.activeFile = this.directory.resolve(ACTIVE_FILE);
        this.backupFile = this.directory.resolve(BACKUP_FILE);
        this.lockFile = this.directory.resolve("source-compatibility-catalog.lock");
        this.fallbackSupplier = fallbackSupplier;
        this.codec = codec;
        this.validator = validator;
    }

    @Override
    public synchronized CompatibilityCatalogLoadResult load() {
        List<String> warnings = new ArrayList<>();
        Optional<StoredCatalog> active = readValid(activeFile, warnings, "activo");
        if (active.isPresent()) {
            return active.get().toLoadResult(CompatibilityCatalogLoadSource.ACTIVE_PERSISTED, warnings);
        }

        Optional<StoredCatalog> backup = readValid(backupFile, warnings, "backup");
        if (backup.isPresent()) {
            warnings.add("El catálogo activo no fue utilizable; se cargó el último backup válido.");
            return backup.get().toLoadResult(CompatibilityCatalogLoadSource.BACKUP_RECOVERY, warnings);
        }

        CompatibilityCatalog fallback = requireValidFallback();
        byte[] bytes = codec.encode(fallback).getBytes(StandardCharsets.UTF_8);
        warnings.add("No existe un snapshot persistido utilizable; se usó la semilla embebida.");
        return new CompatibilityCatalogLoadResult(
                fallback,
                CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK,
                CompatibilityCatalogDigest.sha256(bytes),
                warnings
        );
    }

    @Override
    public synchronized CompatibilityCatalogUpdateResult replace(
            CompatibilityCatalog candidate,
            String expectedSha256
    ) {
        CompatibilityCatalogValidation validation = validator.validate(candidate);
        if (!validation.valid()) {
            return rejected(candidate, "Catálogo candidato inválido: " + String.join(" | ", validation.errors()));
        }

        byte[] candidateBytes = codec.encode(candidate).getBytes(StandardCharsets.UTF_8);
        String candidateSha = CompatibilityCatalogDigest.sha256(candidateBytes);
        String expected = normalizeHash(expectedSha256);
        if (!expected.isBlank() && !expected.equals(candidateSha)) {
            return rejected(candidate, "Checksum SHA-256 inesperado; el candidato no se activó.");
        }

        try {
            Files.createDirectories(directory);
            try (FileChannel channel = FileChannel.open(lockFile,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock ignored = channel.lock()) {
                return replaceUnderLock(candidate, candidateBytes, candidateSha);
            }
        } catch (IOException exception) {
            return rejected(candidate, "No se pudo activar el catálogo de forma segura: " + exception.getMessage());
        }
    }

    private CompatibilityCatalogUpdateResult replaceUnderLock(
            CompatibilityCatalog candidate,
            byte[] candidateBytes,
            String candidateSha
    ) throws IOException {
        Optional<StoredCatalog> current = readValid(activeFile, new ArrayList<>(), "activo");
        if (current.isPresent()) {
            if (current.get().sha256().equals(candidateSha)) {
                return new CompatibilityCatalogUpdateResult(
                        CompatibilityCatalogUpdateStatus.UNCHANGED,
                        current.get().catalog().metadata(),
                        candidateSha,
                        List.of("El snapshot candidato ya es el catálogo activo.")
                );
            }
            if (current.get().catalog().metadata().revision().equals(candidate.metadata().revision())) {
                return rejected(candidate,
                        "La revisión " + candidate.metadata().revision()
                                + " ya está activa con contenido diferente; se rechazó la colisión.");
            }
        }

        Path candidateStage = directory.resolve(ACTIVE_FILE + ".candidate-" + UUID.randomUUID());
        Path backupStage = directory.resolve(BACKUP_FILE + ".stage-" + UUID.randomUUID());
        try {
            writeForced(candidateStage, candidateBytes);
            StoredCatalog staged = readRequiredValid(candidateStage);
            if (!staged.sha256().equals(candidateSha)) {
                throw new IOException("El snapshot staged cambió antes de la activación.");
            }

            if (current.isPresent()) {
                Files.copy(activeFile, backupStage, StandardCopyOption.REPLACE_EXISTING);
                forceExistingFile(backupStage);
                moveReplace(backupStage, backupFile);
            }

            moveReplace(candidateStage, activeFile);
            StoredCatalog activated = readRequiredValid(activeFile);
            if (!activated.sha256().equals(candidateSha)) {
                rollbackFromBackup();
                throw new IOException("La verificación posterior a la activación no coincide con el candidato.");
            }
            return new CompatibilityCatalogUpdateResult(
                    CompatibilityCatalogUpdateStatus.UPDATED,
                    activated.catalog().metadata(),
                    activated.sha256(),
                    List.of("Catálogo activado mediante sustitución atómica.")
            );
        } finally {
            Files.deleteIfExists(candidateStage);
            Files.deleteIfExists(backupStage);
        }
    }

    private Optional<StoredCatalog> readValid(Path file, List<String> warnings, String label) {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(readRequiredValid(file));
        } catch (RuntimeException | IOException exception) {
            warnings.add("El catálogo " + label + " no es utilizable: " + exception.getMessage());
            return Optional.empty();
        }
    }

    private StoredCatalog readRequiredValid(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        CompatibilityCatalog catalog = codec.decode(new String(bytes, StandardCharsets.UTF_8));
        CompatibilityCatalogValidation validation = validator.validate(catalog);
        if (!validation.valid()) {
            throw new IllegalArgumentException("Snapshot inválido: " + String.join(" | ", validation.errors()));
        }
        return new StoredCatalog(catalog, CompatibilityCatalogDigest.sha256(bytes));
    }

    private CompatibilityCatalog requireValidFallback() {
        CompatibilityCatalog fallback = fallbackSupplier.get();
        CompatibilityCatalogValidation validation = validator.validate(fallback);
        if (!validation.valid()) {
            throw new IllegalStateException("La semilla embebida de compatibilidad es inválida: "
                    + String.join(" | ", validation.errors()));
        }
        return fallback;
    }

    private void rollbackFromBackup() {
        try {
            if (Files.isRegularFile(backupFile)) {
                Path rollback = directory.resolve(ACTIVE_FILE + ".rollback-" + UUID.randomUUID());
                try {
                    Files.copy(backupFile, rollback, StandardCopyOption.REPLACE_EXISTING);
                    forceExistingFile(rollback);
                    moveReplace(rollback, activeFile);
                } finally {
                    Files.deleteIfExists(rollback);
                }
            }
        } catch (IOException ignored) {
            // El load() aún conserva fallback explícito si la restauración física no es posible.
        }
    }

    private static void writeForced(Path file, byte[] bytes) throws IOException {
        try (FileChannel channel = FileChannel.open(file,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
            channel.force(true);
        }
    }

    private static void forceExistingFile(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private static void moveReplace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private CompatibilityCatalogUpdateResult rejected(CompatibilityCatalog candidate, String message) {
        CompatibilityCatalogLoadResult active = load();
        return new CompatibilityCatalogUpdateResult(
                CompatibilityCatalogUpdateStatus.REJECTED,
                active.catalog().metadata(),
                active.sha256(),
                List.of(message)
        );
    }

    private static String normalizeHash(String value) {
        String normalized = value == null ? "" : value.strip().toLowerCase();
        if (!normalized.isBlank() && !normalized.matches("[0-9a-f]{64}")) {
            return "invalid:" + normalized;
        }
        return normalized;
    }

    private record StoredCatalog(CompatibilityCatalog catalog, String sha256) {
        CompatibilityCatalogLoadResult toLoadResult(
                CompatibilityCatalogLoadSource source,
                List<String> warnings
        ) {
            return new CompatibilityCatalogLoadResult(catalog, source, sha256, warnings);
        }
    }
}
