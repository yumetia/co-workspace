package com.coworkspace.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "L'email est obligatoire.")
        @Email(message = "L'email n'est pas valide.")
        @Size(max = 255, message = "L'email ne doit pas dépasser 255 caractères.")
        String email,

        // 72 caractères : limite de BCrypt, au-delà le reste serait ignoré silencieusement
        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères.")
        @Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$",
                message = "Le mot de passe doit contenir au moins une lettre et un chiffre.")
        String password,

        @NotBlank(message = "Le prénom est obligatoire.")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères.")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères.")
        String lastName,

        @Pattern(regexp = "^$|^[0-9+ .()-]{6,20}$", message = "Le numéro de téléphone n'est pas valide.")
        String phone) {

    public RegisterRequest {
        email = email == null ? null : email.strip();
    }
}
