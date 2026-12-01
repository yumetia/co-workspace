package com.coworkspace.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Champs modifiables du profil : l'email et le rôle n'en font volontairement pas partie. */
public record UpdateProfileRequest(
        @NotBlank(message = "Le prénom est obligatoire.")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères.")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères.")
        String lastName,

        @Pattern(regexp = "^$|^[0-9+ .()-]{6,20}$", message = "Le numéro de téléphone n'est pas valide.")
        String phone) {
}
