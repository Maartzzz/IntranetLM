package com.lmoving.intranet.cic.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CicInduccionFileStorageService {

    private static final long MAX_BYTES = 500L * 1024L * 1024L;
    private static final Set<String> EXTENSIONES = Set.of(".mp4", ".webm", ".ogv");
    private final Path uploadDirectory;

    public CicInduccionFileStorageService(
            @Value("${app.cic.inducciones-upload-dir:uploads/cic/inducciones}") String uploadDir) {
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDirectory);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el directorio de inducciones", e);
        }
    }

    public String store(MultipartFile file) {
        validar(file);
        String original = file.getOriginalFilename().replace("\\", "/");
        String safeName = Paths.get(original).getFileName().toString();
        String extension = safeName.substring(safeName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        String filename = UUID.randomUUID() + extension;
        Path destination = uploadDirectory.resolve(filename).normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Nombre de archivo inválido");
        }

        try {
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el video de inducción", e);
        }
        return filename;
    }

    public Resource load(String filename) {
        if (filename == null || filename.isBlank()
                || filename.contains("/") || filename.contains("\\")
                || filename.equals(".") || filename.equals("..")) {
            throw new IllegalArgumentException("Nombre de archivo inválido");
        }
        Path file = uploadDirectory.resolve(filename).normalize();
        if (!file.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Ruta de archivo inválida");
        }
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalArgumentException("Video no encontrado");
            }
            return resource;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el video", e);
        }
    }

    public void delete(String filename) {
        if (filename == null || filename.isBlank()
                || filename.contains("/") || filename.contains("\\")) return;
        try {
            Files.deleteIfExists(uploadDirectory.resolve(filename).normalize());
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo eliminar el video", e);
        }
    }

    private void validar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Selecciona un video para subir");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("El video no puede superar los 500 MB");
        }
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank() || !original.contains(".")) {
            throw new IllegalArgumentException("El video debe tener una extensión válida");
        }
        String safeName = Paths.get(original.replace("\\", "/")).getFileName().toString();
        String extension = safeName.substring(safeName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (!EXTENSIONES.contains(extension)) {
            throw new IllegalArgumentException("Formato no permitido. Usa MP4, WEBM u OGV");
        }
        String mime = file.getContentType();
        if (mime != null && !mime.isBlank()
                && !mime.toLowerCase(Locale.ROOT).startsWith("video/")) {
            throw new IllegalArgumentException("El archivo seleccionado no parece ser un video");
        }
    }
}
