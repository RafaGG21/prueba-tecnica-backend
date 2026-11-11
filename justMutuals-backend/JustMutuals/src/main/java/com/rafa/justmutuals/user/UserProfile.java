package com.rafa.justmutuals.user;

import com.rafa.justmutuals.shared.model.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class UserProfile extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 80)
    private String displayName;

    @Column(length = 500)
    private String bio;

    private LocalDate birthDate;

    @Column(length = 100)
    private String city;

    private Double latitude;

    private Double longitude;

    private Instant locationUpdatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_interests", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "interest", nullable = false, length = 60)
    private Set<String> interests = new LinkedHashSet<>();

    /** Planes que al usuario le gustaria hacer (p.ej. "ir a un concierto", "hacer una ruta"). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_plans", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "plan", nullable = false, length = 100)
    private Set<String> plans = new LinkedHashSet<>();

    protected UserProfile() {
    }

    public UserProfile(String email, String passwordHash, String displayName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
    }

    public void updateProfile(String displayName, String bio, LocalDate birthDate, String city) {
        this.displayName = displayName;
        this.bio = bio;
        this.birthDate = birthDate;
        this.city = city;
    }

    public void replaceInterests(Collection<String> values) {
        replace(interests, values);
    }

    public void replacePlans(Collection<String> values) {
        replace(plans, values);
    }

    private static void replace(Set<String> target, Collection<String> values) {
        target.clear();
        if (values != null) {
            target.addAll(values);
        }
    }

    /** Un perfil esta completo cuando tiene al menos un gusto y un plan. */
    public boolean isProfileComplete() {
        return !interests.isEmpty() && !plans.isEmpty();
    }

    public void updateLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.locationUpdatedAt = Instant.now();
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean hasLocation() {
        return latitude != null && longitude != null;
    }

    public Integer getAge() {
        return birthDate == null ? null : Period.between(birthDate, LocalDate.now()).getYears();
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBio() {
        return bio;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getCity() {
        return city;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public Set<String> getInterests() {
        return interests;
    }

    public Set<String> getPlans() {
        return plans;
    }
}
