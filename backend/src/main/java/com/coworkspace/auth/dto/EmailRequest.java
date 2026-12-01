package com.coworkspace.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Corps des demandes qui ne portent qu'un email (renvoi du lien de confirmation, mot de passe oublié). */
public record EmailRequest(
        @NotBlank(message = "L'email est obligatoire.")
        @Email(message = "L'email n'est pas valide.")
        String email) {

    public EmailRequest {
        email = email == null ? null : email.strip();
    }
}
