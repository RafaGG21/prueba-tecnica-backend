package com.rafa.justmutuals.auth;

import com.rafa.justmutuals.user.UserDtos;
import com.rafa.justmutuals.user.UserDtos.MyProfile;
import java.util.List;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String password,
            @NotBlank @Size(max = 80) String displayName,
            // Opcionales: se pueden enviar en el registro o completarlos despues con PUT /api/users/me
            @Size(max = UserDtos.MAX_INTERESTS) List<@NotBlank @Size(max = 60) String> interests,
            @Size(max = UserDtos.MAX_PLANS) List<@NotBlank @Size(max = 100) String> plans) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record ForgotPasswordRequest(@NotBlank @Email String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String newPassword) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String newPassword) {
    }

    public record AuthResponse(String token, MyProfile user) {
    }

    public record MessageResponse(String message) {
    }
}
