package org.example.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Slf4j
final class ImageStorage {
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp",
            "image/gif", ".gif", "image/avif", ".avif"
    );

    private ImageStorage() {}

    static String save(String folder, MultipartFile file) {
        String mime = file.getContentType();
        String extension = mime == null ? null : EXTENSIONS.get(mime);
        if (file.isEmpty() || extension == null) {
            throw new IllegalArgumentException("Допустимые форматы фото: JPEG, PNG, WebP, GIF и AVIF");
        }

        String filename = UUID.randomUUID() + extension;
        Path directory = Path.of("img", folder);
        Path path = directory.resolve(filename);
        try {
            Files.createDirectories(directory);
            try (var stream = file.getInputStream()) {
                Files.copy(stream, path);
            }
        } catch (IOException ex) {
            delete(path);
            throw new IllegalStateException("Ошибка при сохранении фотографии", ex);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) delete(path);
            }
        });
        return "/img/" + folder + "/" + filename;
    }

    static void deleteAfterCommit(String folder, String url) {
        String prefix = "/img/" + folder + "/";
        if (url == null || !url.startsWith(prefix)) return;
        String filename = url.substring(prefix.length());
        if (!filename.matches("[0-9a-f-]{36}\\.(jpg|png|webp|gif|avif)")) return;
        Path path = Path.of("img", folder, filename);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delete(path);
            }
        });
    }

    private static void delete(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Не удалось удалить файл {}", path, ex);
        }
    }
}
