package com.coworkspace.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Jeton reçu dans un lien envoyé par email. */
public record TokenRequest(@NotBlank(message = "Le lien est incomplet.") String token) {
}
