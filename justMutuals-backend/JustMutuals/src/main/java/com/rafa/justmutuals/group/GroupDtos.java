package com.rafa.justmutuals.group;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class GroupDtos {

    private GroupDtos() {
    }

    public record CreateGroupRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @NotBlank @Pattern(regexp = "^https://chat\\.whatsapp\\.com/(invite/)?[A-Za-z0-9]{10,40}/?$",
                    message = "debe ser un enlace de invitacion de WhatsApp (https://chat.whatsapp.com/...)")
            String inviteLink,
            @NotBlank @Size(max = 100) String interest, // tema: un gusto o un plan
            @Size(max = 100) String city,
            /* true: el grupo se situa en la ubicacion actual del creador; false/null: grupo online. */
            Boolean useMyLocation) {

        public boolean local() {
            return Boolean.TRUE.equals(useMyLocation);
        }
    }

    public record GroupResponse(UUID id, String name, String description, String inviteLink, String interest,
                                String city, Double distanceKm, boolean matchesMe, boolean mine,
                                String ownerName, Instant createdAt) {
    }
}
