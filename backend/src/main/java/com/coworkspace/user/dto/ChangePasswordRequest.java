package com.coworkspace.user.dto;

import com.coworkspace.common.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank(message = "Le mot de passe actuel est obligatoire.") String currentPassword,
        @StrongPassword String newPassword) {
}
