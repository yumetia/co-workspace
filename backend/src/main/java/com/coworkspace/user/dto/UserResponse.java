package com.coworkspace.user.dto;

import com.coworkspace.user.Role;
import com.coworkspace.user.User;
import com.coworkspace.user.UserStatus;
import java.time.Instant;

/** Représentation publique d'un utilisateur (jamais de mot de passe ni de hash). */
public record UserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String photoUrl,
        Role role,
        UserStatus status,
        boolean emailVerified,
        Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getPhotoUrl(),
                user.getRole(),
                user.getStatus(),
                user.isEmailVerified(),
                user.getCreatedAt());
    }
}
