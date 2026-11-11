package com.rafa.justmutuals.user;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Collection;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public static final int MAX_INTERESTS = 20;
    public static final int MAX_PLANS = 20;

    /** Orden alfabetico estable para que el frontend siempre reciba lo mismo. */
    public static List<String> sorted(Collection<String> values) {
        return values.stream().sorted().toList();
    }

    /**
     * Perfil propio (incluye email). profileComplete=false indica al frontend que debe
     * llevar al usuario a completar gustos y planes.
     */
    public record MyProfile(UUID id, String email, String displayName, String bio, LocalDate birthDate,
                            Integer age, String city, List<String> interests, List<String> plans,
                            boolean hasLocation, boolean profileComplete) {
        public static MyProfile of(UserProfile u) {
            return new MyProfile(u.getId(), u.getEmail(), u.getDisplayName(), u.getBio(), u.getBirthDate(),
                    u.getAge(), u.getCity(), sorted(u.getInterests()), sorted(u.getPlans()), u.hasLocation(),
                    u.isProfileComplete());
        }
    }

    /** Perfil visible por otros usuarios: sin email ni coordenadas. */
    public record PublicProfile(UUID id, String displayName, String bio, Integer age, String city,
                                List<String> interests, List<String> plans) {
        public static PublicProfile of(UserProfile u) {
            return new PublicProfile(u.getId(), u.getDisplayName(), u.getBio(), u.getAge(), u.getCity(),
                    sorted(u.getInterests()), sorted(u.getPlans()));
        }
    }

    /** Usuario cercano con lo que tiene en comun conmigo. score = gustos comunes + planes comunes. */
    public record NearbyUser(UUID id, String displayName, String bio, Integer age, String city,
                             List<String> interests, List<String> plans,
                             List<String> sharedInterests, List<String> sharedPlans,
                             int score, double distanceKm) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 80) String displayName,
            @Size(max = 500) String bio,
            @Past LocalDate birthDate,
            @Size(max = 100) String city,
            @NotEmpty(message = "anade al menos un gusto")
            @Size(max = MAX_INTERESTS, message = "maximo " + MAX_INTERESTS + " gustos")
            List<@NotBlank @Size(max = 60) String> interests,
            @NotEmpty(message = "anade al menos un plan")
            @Size(max = MAX_PLANS, message = "maximo " + MAX_PLANS + " planes")
            List<@NotBlank @Size(max = 100) String> plans) {
    }

    public record LocationRequest(
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {
    }

    /** Sugerencias: gusto o plan y cuantos usuarios lo tienen. */
    public record TagCount(String value, long users) {
    }
}
