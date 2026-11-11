package com.rafa.justmutuals.auth;

import com.rafa.justmutuals.auth.AuthDtos.AuthResponse;
import com.rafa.justmutuals.auth.AuthDtos.RegisterRequest;
import com.rafa.justmutuals.security.Tokens;
import com.rafa.justmutuals.user.UserDtos.MyProfile;
import com.rafa.justmutuals.user.UserProfile;
import com.rafa.justmutuals.user.UserProfileRepository;
import com.rafa.justmutuals.user.UserService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserProfileRepository users;
    private final AuthSessionRepository sessions;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final MailService mail;
    private final Duration sessionDuration;
    private final Duration resetDuration;
    private final String resetPasswordUrl;

    public AuthService(UserProfileRepository users, AuthSessionRepository sessions,
                       PasswordResetTokenRepository resetTokens, PasswordEncoder passwordEncoder, MailService mail,
                       @Value("${app.auth.session-days}") long sessionDays,
                       @Value("${app.auth.reset-token-minutes}") long resetMinutes,
                       @Value("${app.frontend.reset-password-url}") String resetPasswordUrl) {
        this.users = users;
        this.sessions = sessions;
        this.resetTokens = resetTokens;
        this.passwordEncoder = passwordEncoder;
        this.mail = mail;
        this.sessionDuration = Duration.ofDays(sessionDays);
        this.resetDuration = Duration.ofMinutes(resetMinutes);
        this.resetPasswordUrl = resetPasswordUrl;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email");
        }
        UserProfile user = new UserProfile(email, passwordEncoder.encode(req.password()), req.displayName().trim());
        user.replaceInterests(UserService.normalizeTags(req.interests()));
        user.replacePlans(UserService.normalizeTags(req.plans()));
        user = users.save(user);
        return new AuthResponse(createSession(user), MyProfile.of(user));
    }

    @Transactional
    public AuthResponse login(String rawEmail, String password) {
        UserProfile user = users.findByEmailIgnoreCase(normalizeEmail(rawEmail))
                .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Email o contrasena incorrectos"));
        return new AuthResponse(createSession(user), MyProfile.of(user));
    }

    public void logout(String token) {
        if (token != null) {
            sessions.deleteByTokenHash(Tokens.hash(token));
        }
    }

    /**
     * Siempre "funciona" de cara al cliente para no revelar que emails estan registrados.
     */
    @Transactional
    public void forgotPassword(String rawEmail) {
        users.findByEmailIgnoreCase(normalizeEmail(rawEmail)).ifPresent(user -> {
            String token = Tokens.newToken();
            resetTokens.save(new PasswordResetToken(Tokens.hash(token), user, Instant.now().plus(resetDuration)));
            String link = resetPasswordUrl + (resetPasswordUrl.contains("?") ? "&" : "?") + "token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
            mail.send(user.getEmail(), "JustMutuals - Restablecer contrasena", """
                    Hola %s,

                    Hemos recibido una solicitud para restablecer tu contrasena.
                    Abre este enlace (caduca en %d minutos):

                    %s

                    Si no lo has pedido tu, ignora este mensaje.
                    """.formatted(user.getDisplayName(), resetDuration.toMinutes(), link));
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken reset = resetTokens.findByTokenHash(Tokens.hash(token))
                .filter(t -> t.isUsable(Instant.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El enlace no es valido o ha caducado"));
        UserProfile user = reset.getUser();
        user.changePassword(passwordEncoder.encode(newPassword));
        reset.markUsed();
        // Cierra todas las sesiones abiertas (y limpia las caducadas).
        sessions.deleteByUserOrExpired(user, Instant.now());
    }

    @Transactional
    public AuthResponse changePassword(java.util.UUID userId, String currentPassword, String newPassword) {
        UserProfile user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion no valida"));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contrasena actual no es correcta");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La nueva contrasena debe ser distinta de la actual");
        }
        user.changePassword(passwordEncoder.encode(newPassword));
        // Cierra todas las sesiones (incluida la actual) y abre una nueva para este dispositivo.
        sessions.deleteByUserOrExpired(user, Instant.now());
        return new AuthResponse(createSession(user), MyProfile.of(user));
    }

    private String createSession(UserProfile user) {
        String token = Tokens.newToken();
        sessions.save(new AuthSession(Tokens.hash(token), user, Instant.now().plus(sessionDuration)));
        return token;
    }
}
