package com.railconnectai.evidence;

import com.railconnectai.users.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

@Service
public class EvidenceStorageService {

    private static final long MAX_BYTES = 10L * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf", "video/mp4"
    );

    private final EvidenceFileRepository evidenceFileRepository;
    private final Path storageRoot;

    public EvidenceStorageService(EvidenceFileRepository evidenceFileRepository,
                                  @Value("${railconnect.storage.path:storage/evidence}") String storagePath) {
        this.evidenceFileRepository = evidenceFileRepository;
        this.storageRoot = Path.of(storagePath).toAbsolutePath().normalize();
    }

    @Transactional
    public EvidenceFile store(String reportType, Long reportId, String filename,
                              String contentType, byte[] data, User uploader) {
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Uploaded file cannot be empty.");
        }
        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("File exceeds maximum allowed size of 10 MB.");
        }
        String normalizedType = contentType != null ? contentType.toLowerCase().trim() : "";
        if (!ALLOWED_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("Unsupported file type: " + contentType
                    + ". Allowed: JPEG, PNG, WEBP, PDF, MP4.");
        }

        String safeName = filename != null ? Path.of(filename).getFileName().toString() : "evidence.bin";
        String storageKey = reportType.toLowerCase() + "/" + reportId + "/" + UUID.randomUUID() + "_" + safeName;
        Path target = storageRoot.resolve(storageKey).normalize();
        if (!target.startsWith(storageRoot)) {
            throw new SecurityException("Invalid storage path.");
        }

        try {
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store evidence file.", ex);
        }

        return evidenceFileRepository.save(new EvidenceFile(
                reportType.toUpperCase(), reportId, safeName, normalizedType, data.length, storageKey, uploader));
    }
}
