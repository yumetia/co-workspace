package com.coworkspace.auth.dto;

import com.coworkspace.user.dto.UserResponse;
import java.time.Instant;

/** Réponse à une connexion réussie. */
public record AuthResponse(String token, Instant expiresAt, UserResponse user) {
}
