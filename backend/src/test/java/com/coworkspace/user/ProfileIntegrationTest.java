package com.coworkspace.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/** Profil de l'utilisateur connecté : informations, mot de passe, photo. */
class ProfileIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "alice@example.com";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};

    @Autowired
    private PhotoStorageService photoStorage;

    private String token;

    @BeforeEach
    void logIn() throws Exception {
        createActiveUser(EMAIL);
        token = tokenFor(EMAIL);
    }

    @Test
    void profileUpdateCannotChangeEmailOrRole() throws Exception {
        mockMvc.perform(put("/api/users/me").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alicia","lastName":"Martin","phone":"06 00 00 00 00",
                                 "email":"pirate@example.com","role":"ADMIN","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Alicia"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void passwordIsNotChangedWhenCurrentPasswordIsWrong() throws Exception {
        changePassword("Wrong1234", "Nouveau456").andExpect(status().isBadRequest());
        login(EMAIL, PASSWORD).andExpect(status().isOk());

        changePassword(PASSWORD, "Nouveau456").andExpect(status().isNoContent());
        login(EMAIL, "Nouveau456").andExpect(status().isOk());
    }

    @Test
    void fileThatIsNotReallyAnImageIsRejectedAndNotStored() throws Exception {
        long filesBefore = storedPhotoCount();
        MockMultipartFile disguised = new MockMultipartFile("file", "photo.jpg", MediaType.IMAGE_JPEG_VALUE,
                "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/users/me/photo").file(disguised).header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());

        assertThat(storedPhotoCount()).isEqualTo(filesBefore);
    }

    @Test
    void photoIsStoredUnderServerNameServedAndOldFileDeletedOnReplacement() throws Exception {
        String firstUrl = uploadPng("../../../etc/evil.png");
        assertThat(firstUrl).as("le nom fourni par l'utilisateur est ignoré")
                .matches(PhotoStorageService.PUBLIC_URL_PREFIX + "[0-9a-f-]{36}\\.png");
        mockMvc.perform(get(firstUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        String secondUrl = uploadPng("new.png");

        assertThat(fileOf(firstUrl)).doesNotExist();
        assertThat(fileOf(secondUrl)).exists();
    }

    private org.springframework.test.web.servlet.ResultActions changePassword(String current, String next)
            throws Exception {
        return mockMvc.perform(put("/api/users/me/password").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next)));
    }

    private String uploadPng(String originalName) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", originalName, MediaType.IMAGE_PNG_VALUE, PNG);
        String body = mockMvc.perform(multipart("/api/users/me/photo").file(file).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.photoUrl");
    }

    private Path fileOf(String photoUrl) {
        return photoStorage.directory().resolve(photoUrl.substring(PhotoStorageService.PUBLIC_URL_PREFIX.length()));
    }

    private long storedPhotoCount() throws Exception {
        try (Stream<Path> files = Files.list(photoStorage.directory())) {
            return files.count();
        }
    }
}
