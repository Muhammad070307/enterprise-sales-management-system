
package com.esms.settings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Service
public class BackupService {

    private final Environment environment;

    @Value("${esms.backup.directory:C:/ESMS-Backups}")
    private String backupDirectory;

    @Value("${esms.backup.pg-dump:C:/Program Files/PostgreSQL/18/bin/pg_dump.exe}")
    private String pgDumpPath;

    public BackupService(Environment environment) {
        this.environment = environment;
    }

    public record BackupInfo(
            String fileName,
            long sizeBytes,
            Instant createdAt
    ) {}

    public BackupInfo createBackup() {
        try {
            Path directory = Paths.get(backupDirectory);
            Files.createDirectories(directory);

            String jdbcUrl = environment.getRequiredProperty(
                    "spring.datasource.url"
            );

            String username = environment.getRequiredProperty(
                    "spring.datasource.username"
            );

            String password = environment.getRequiredProperty(
                    "spring.datasource.password"
            );

            if (!Files.isRegularFile(Paths.get(pgDumpPath))) {
                throw new IllegalStateException(
                        "PostgreSQL pg_dump utility was not found."
                );
            }

            if (!jdbcUrl.startsWith("jdbc:postgresql://")) {
                throw new IllegalStateException(
                        "The configured database is not PostgreSQL."
                );
            }

            URI uri = URI.create(
                    jdbcUrl.substring("jdbc:".length())
            );

            String database = uri.getPath().replaceFirst("^/", "");

            if (database.isBlank()) {
                throw new IllegalStateException(
                        "Database name could not be determined."
                );
            }

            String timestamp = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
            );

            String fileName = "esms-backup-" + timestamp + ".dump";

            Path backupFile = directory.resolve(fileName);
            Path logFile = directory.resolve(fileName + ".log");

            ProcessBuilder builder = new ProcessBuilder(
                    pgDumpPath,
                    "--host=" + uri.getHost(),
                    "--port=" + (uri.getPort() == -1 ? "5432" : uri.getPort()),
                    "--username=" + username,
                    "--no-password",
                    "--format=custom",
                    "--no-owner",
                    "--no-acl",
                    "--file=" + backupFile,
                    database
            );

            builder.environment().put("PGPASSWORD", password);
            builder.redirectErrorStream(true);
            builder.redirectOutput(logFile.toFile());

            Process process = builder.start();

            boolean completed = process.waitFor(
                    10, TimeUnit.MINUTES
            );

            if (!completed) {
                process.destroyForcibly();
                throw new IllegalStateException(
                        "Database backup timed out."
                );
            }

            String output = Files.exists(logFile)
                    ? Files.readString(logFile)
                    : "";

            Files.deleteIfExists(logFile);

            if (process.exitValue() != 0) {
                Files.deleteIfExists(backupFile);
                throw new IllegalStateException(
                        "Database backup failed: " + output
                );
            }

            if (!Files.exists(backupFile)
                    || Files.size(backupFile) == 0) {
                Files.deleteIfExists(backupFile);
                throw new IllegalStateException(
                        "Backup file was not created correctly."
                );
            }

            return getBackupInfo(backupFile);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to create database backup: " + e.getMessage(), e
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Database backup was interrupted.", e
            );
        }
    }

    public List<BackupInfo> getBackups() {
        try {
            Path directory = Paths.get(backupDirectory);

            if (!Files.exists(directory)) {
                return List.of();
            }

            try (Stream<Path> files = Files.list(directory)) {
                return files
                        .filter(Files::isRegularFile)
                        .filter(path -> path.getFileName()
                                .toString().endsWith(".dump"))
                        .map(this::getBackupInfo)
                        .sorted(Comparator.comparing(
                                BackupInfo::createdAt
                        ).reversed())
                        .toList();
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to read backup history.", e
            );
        }
    }

    public Path getBackupFile(String fileName) {
        if (fileName == null
                || !fileName.matches("esms-backup-[0-9]{8}-[0-9]{6}\\.dump")) {
            throw new IllegalArgumentException(
                    "Invalid backup filename."
            );
        }

        Path directory = Paths.get(backupDirectory)
                .toAbsolutePath().normalize();

        Path file = directory.resolve(fileName)
                .toAbsolutePath().normalize();

        if (!file.startsWith(directory)
                || !Files.isRegularFile(file)) {
            throw new IllegalArgumentException(
                    "Backup file was not found."
            );
        }

        return file;
    }

    private BackupInfo getBackupInfo(Path file) {
        try {
            return new BackupInfo(
                    file.getFileName().toString(),
                    Files.size(file),
                    Files.getLastModifiedTime(file)
                            .toInstant()
            );
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to read backup file information.", e
            );
        }
    }
}
