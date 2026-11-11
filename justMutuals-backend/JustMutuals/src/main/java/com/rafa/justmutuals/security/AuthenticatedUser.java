package com.rafa.justmutuals.security;

import java.util.UUID;

/** Principal que se coloca en el SecurityContext tras validar el token de sesion. */
public record AuthenticatedUser(UUID id, String email) {
}
