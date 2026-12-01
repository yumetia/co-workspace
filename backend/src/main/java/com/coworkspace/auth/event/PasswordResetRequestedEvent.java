package com.coworkspace.auth.event;

/** Un lien de réinitialisation du mot de passe doit être envoyé. */
public record PasswordResetRequestedEvent(String email, String firstName, String token) {
}
