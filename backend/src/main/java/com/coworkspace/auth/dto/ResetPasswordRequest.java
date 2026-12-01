package com.coworkspace.auth.dto;

import com.coworkspace.common.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(
        @NotBlank(message = "Le lien est incomplet.") String token,
        @StrongPassword String password) {
}
