
package com.esms.settings;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/v1/settings/backup")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class BackupController {

    private final BackupService backupService;

    public BackupController(BackupService backupService) {
        this.backupService = backupService;
    }

    @GetMapping
    public List<BackupService.BackupInfo> getBackups() {
        return backupService.getBackups();
    }

    @PostMapping("/create")
    public BackupService.BackupInfo createBackup() {
        return backupService.createBackup();
    }

    @GetMapping("/download/{fileName:.+}")
    public ResponseEntity<Resource> downloadBackup(
            @PathVariable String fileName
    ) {
        Path file = backupService.getBackupFile(fileName);

        Resource resource = new FileSystemResource(file);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(file.getFileName().toString())
                                .build()
                                .toString()
                )
                .body(resource);
    }
}