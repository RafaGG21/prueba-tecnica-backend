package com.rafa.justmutuals.group;

import com.rafa.justmutuals.shared.model.BaseEntity;
import com.rafa.justmutuals.user.UserProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Grupo de WhatsApp publicado por un usuario (se guarda solo el enlace de invitacion). */
@Entity
@Table(name = "whatsapp_groups")
public class WhatsappGroup extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, unique = true)
    private String inviteLink;

    @Column(nullable = false, length = 100)
    private String interest;

    @Column(length = 100)
    private String city;

    /** Null = grupo online / sin ubicacion concreta. */
    private Double latitude;

    private Double longitude;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private UserProfile owner;

    protected WhatsappGroup() {
    }

    public WhatsappGroup(String name, String description, String inviteLink, String interest, String city,
                         Double latitude, Double longitude, UserProfile owner) {
        this.name = name;
        this.description = description;
        this.inviteLink = inviteLink;
        this.interest = interest;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
        this.owner = owner;
    }

    public boolean hasLocation() {
        return latitude != null && longitude != null;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getInviteLink() {
        return inviteLink;
    }

    public String getInterest() {
        return interest;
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

    public UserProfile getOwner() {
        return owner;
    }
}
