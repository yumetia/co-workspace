package com.coworkspace.user;

import com.coworkspace.common.config.AppProperties;
import com.coworkspace.common.exception.BusinessException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stocke les photos de profil sur le disque.
 * Sécurité : le format est déterminé par le contenu réel du fichier (pas par son nom ni par l'en-tête envoyé
 * par le navigateur), et le nom est un UUID généré par le serveur : aucun nom fourni par l'utilisateur
 * n'est jamais utilisé comme chemin.
 */
@Service
public class PhotoStorageService {

    public static final String PUBLIC_URL_PREFIX = "/api/uploads/photos/";

    private static final Logger log = LoggerFactory.getLogger(PhotoStorageService.class);
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f-]{36}\\.(jpg|png|webp)$");
    private static final int HEADER_SIZE = 12;

    private final Path directory;

    public PhotoStorageService(AppProperties properties) {
        this.directory = Path.of(properties.uploadDir(), "photos").toAbsolutePath().normalize();
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de créer le dossier des photos : " + directory, e);
        }
    }

    public Path directory() {
        return directory;
    }

    /** Enregistre la photo et renvoie son URL publique. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Aucun fichier reçu.");
        }
        String fileName = UUID.randomUUID() + "." + detectExtension(file);
        try (InputStream content = file.getInputStream()) {
            Files.copy(content, directory.resolve(fileName));
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'enregistrer la photo", e);
        }
        return PUBLIC_URL_PREFIX + fileName;
    }

    /** Supprime le fichier d'une photo enregistrée par ce service ; toute autre valeur est ignorée. */
    public void delete(String photoUrl) {
        storedFile(photoUrl).ifPresent(path -> {
            try {
                Files.deleteIfExists(path);
            } catch (IOException e) {
                log.warn("Impossible de supprimer l'ancienne photo {} : {}", path.getFileName(), e.getMessage());
            }
        });
    }

    private Optional<Path> storedFile(String photoUrl) {
        if (photoUrl == null || !photoUrl.startsWith(PUBLIC_URL_PREFIX)) {
            return Optional.empty();
        }
        String fileName = photoUrl.substring(PUBLIC_URL_PREFIX.length());
        if (!STORED_NAME.matcher(fileName).matches()) {
            return Optional.empty();
        }
        return Optional.of(directory.resolve(fileName));
    }

    private static String detectExtension(MultipartFile file) {
        byte[] header;
        try (InputStream content = file.getInputStream()) {
            header = content.readNBytes(HEADER_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire la photo", e);
        }
        if (startsWith(header, 0xFF, 0xD8, 0xFF)) {
            return "jpg";
        }
        if (startsWith(header, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "png";
        }
        if (header.length == HEADER_SIZE
                && new String(header, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(header, 8, 4, StandardCharsets.US_ASCII).equals("WEBP")) {
            return "webp";
        }
        throw new BusinessException("Format non accepté : la photo doit être une image JPG, PNG ou WebP.");
    }

    private static boolean startsWith(byte[] data, int... signature) {
        if (data.length < signature.length) {
            return false;
        }
        int[] actual = new int[signature.length];
        Arrays.setAll(actual, i -> data[i] & 0xFF);
        return Arrays.equals(actual, signature);
    }
}
