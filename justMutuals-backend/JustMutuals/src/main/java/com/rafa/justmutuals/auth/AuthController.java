package com.rafa.justmutuals.auth;

import com.rafa.justmutuals.auth.AuthDtos.AuthResponse;
import com.rafa.justmutuals.auth.AuthDtos.ChangePasswordRequest;
import com.rafa.justmutuals.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.rafa.justmutuals.auth.AuthDtos.ForgotPasswordRequest;
import com.rafa.justmutuals.auth.AuthDtos.LoginRequest;
import com.rafa.justmutuals.auth.AuthDtos.MessageResponse;
import com.rafa.justmutuals.auth.AuthDtos.RegisterRequest;
import com.rafa.justmutuals.auth.AuthDtos.ResetPasswordRequest;
import com.rafa.justmutuals.security.TokenAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return auth.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req.email(), req.password());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        auth.logout(TokenAuthenticationFilter.extractToken(request));
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        auth.forgotPassword(req.email());
        return new MessageResponse(
                "Si el email esta registrado, recibiras un enlace para restablecer tu contrasena.");
    }

    @PostMapping("/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        auth.resetPassword(req.token(), req.newPassword());
        return new MessageResponse("Contrasena actualizada. Ya puedes iniciar sesion.");
    }

    /** Cambia la contrasena con sesion iniciada. Cierra las demas sesiones y devuelve un token nuevo. */
    @PostMapping("/change-password")
    public AuthResponse changePassword(@AuthenticationPrincipal AuthenticatedUser me,
                                       @Valid @RequestBody ChangePasswordRequest req) {
        return auth.changePassword(me.id(), req.currentPassword(), req.newPassword());
    }
}
