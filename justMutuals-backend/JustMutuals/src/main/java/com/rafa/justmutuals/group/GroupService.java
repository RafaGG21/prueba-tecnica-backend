package com.rafa.justmutuals.group;

import com.rafa.justmutuals.group.GroupDtos.CreateGroupRequest;
import com.rafa.justmutuals.group.GroupDtos.GroupResponse;
import com.rafa.justmutuals.shared.ApiExceptionHandler;
import com.rafa.justmutuals.shared.Geo;
import com.rafa.justmutuals.user.UserProfile;
import com.rafa.justmutuals.user.UserService;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GroupService {

    private final WhatsappGroupRepository groups;
    private final UserService users;

    public GroupService(WhatsappGroupRepository groups, UserService users) {
        this.groups = groups;
        this.users = users;
    }

    /**
     * Busca grupos. Si se indica radiusKm y el usuario tiene ubicacion, solo se muestran los grupos
     * dentro del radio y los grupos online (sin ubicacion). Primero los que encajan con tus gustos,
     * luego por distancia.
     */
    @Transactional(readOnly = true)
    public List<GroupResponse> search(UUID meId, String interestFilter, String q, Double radiusKm) {
        UserProfile me = users.require(meId);
        String interest = UserService.normalizeTag(interestFilter);
        String like = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        boolean geo = me.hasLocation();
        Double radius = radiusKm == null || !geo ? null : UserService.clampRadius(radiusKm);

        return groups.search(interest, like).stream()
                .map(g -> toResponse(g, me, geo))
                .filter(r -> radius == null || r.distanceKm() == null || r.distanceKm() <= radius)
                .sorted(Comparator.comparing(GroupResponse::matchesMe).reversed()
                        .thenComparing(GroupResponse::distanceKm, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(100)
                .toList();
    }

    @Transactional
    public GroupResponse create(UUID meId, CreateGroupRequest req) {
        UserProfile me = users.require(meId);
        String link = req.inviteLink().trim().replaceAll("/$", "");
        if (groups.existsByInviteLink(link)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese grupo ya esta publicado");
        }
        if (req.local() && !me.hasLocation()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Activa tu ubicacion para publicar un grupo local");
        }
        WhatsappGroup g = groups.save(new WhatsappGroup(
                req.name().trim(),
                req.description() == null || req.description().isBlank() ? null : req.description().trim(),
                link,
                UserService.normalizeTag(req.interest()),
                req.city() == null || req.city().isBlank() ? null : req.city().trim(),
                req.local() ? me.getLatitude() : null,
                req.local() ? me.getLongitude() : null,
                me));
        return toResponse(g, me, me.hasLocation());
    }

    @Transactional
    public void delete(UUID meId, UUID groupId) {
        WhatsappGroup g = groups.findById(groupId).orElseThrow(() -> ApiExceptionHandler.notFound("Grupo"));
        if (!g.getOwner().getId().equals(meId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien publico el grupo puede borrarlo");
        }
        groups.delete(g);
    }

    private static GroupResponse toResponse(WhatsappGroup g, UserProfile me, boolean geo) {
        Double distance = geo && g.hasLocation()
                ? Geo.roundKm(Geo.distanceKm(me.getLatitude(), me.getLongitude(), g.getLatitude(), g.getLongitude()))
                : null;
        return new GroupResponse(g.getId(), g.getName(), g.getDescription(), g.getInviteLink(), g.getInterest(),
                g.getCity(), distance, me.getInterests().contains(g.getInterest()) || me.getPlans().contains(g.getInterest()),
                g.getOwner().getId().equals(me.getId()), g.getOwner().getDisplayName(), g.getCreatedAt());
    }
}
