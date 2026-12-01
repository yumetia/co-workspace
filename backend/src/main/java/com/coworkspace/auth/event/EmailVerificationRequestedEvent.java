package com.coworkspace.auth.event;

/** Un lien de confirmation d'email doit être envoyé (inscription ou renvoi). */
public record EmailVerificationRequestedEvent(String email, String firstName, String token) {
}
