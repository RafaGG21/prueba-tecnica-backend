package com.rafa.justmutuals.user;

import com.rafa.justmutuals.shared.ApiExceptionHandler;
import com.rafa.justmutuals.shared.Geo;
import com.rafa.justmutuals.user.UserDtos.MyProfile;
import com.rafa.justmutuals.user.UserDtos.NearbyUser;
import com.rafa.justmutuals.user.UserDtos.PublicProfile;
import com.rafa.justmutuals.user.UserDtos.TagCount;
import com.rafa.justmutuals.user.UserDtos.UpdateProfileRequest;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    public static final double DEFAULT_RADIUS_KM = 25;
    public static final double MAX_RADIUS_KM = 300;

    private final UserProfileRepository users;

    public UserService(UserProfileRepository users) {
        this.users = users;
    }

    /** Normaliza una etiqueta (gusto o plan): minusculas y espacios colapsados. */
    public static String normalizeTag(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return raw.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** Normaliza una lista conservando el orden y eliminando vacios y duplicados. */
    public static Set<String> normalizeTags(Collection<String> raw) {
        Set<String> result = new LinkedHashSet<>();
        if (raw != null) {
            for (String s : raw) {
                String v = normalizeTag(s);
                if (v != null) result.add(v);
            }
        }
        return result;
    }

    public UserProfile require(UUID id) {
        return users.findById(id).orElseThrow(() -> ApiExceptionHandler.notFound("Usuario"));
    }

    @Transactional(readOnly = true)
    public MyProfile me(UUID id) {
        return MyProfile.of(require(id));
    }

    @Transactional
    public MyProfile update(UUID id, UpdateProfileRequest req) {
        UserProfile u = require(id);
        u.updateProfile(req.displayName().trim(), blankToNull(req.bio()), req.birthDate(), blankToNull(req.city()));
        u.replaceInterests(normalizeTags(req.interests()));
        u.replacePlans(normalizeTags(req.plans()));
        return MyProfile.of(u);
    }

    @Transactional
    public MyProfile updateLocation(UUID id, double lat, double lon) {
        UserProfile u = require(id);
        u.updateLocation(lat, lon);
        return MyProfile.of(u);
    }

    @Transactional(readOnly = true)
    public PublicProfile publicProfile(UUID id) {
        return PublicProfile.of(require(id));
    }

    /**
     * Gente cercana. Filtros opcionales: un gusto y/o un plan concretos.
     * Orden: mas cosas en comun (gustos + planes) primero; a igualdad, mas cerca primero.
     */
    @Transactional(readOnly = true)
    public List<NearbyUser> nearby(UUID meId, Double radiusKm, String interestFilter, String planFilter) {
        UserProfile me = require(meId);
        if (!me.hasLocation()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Activa tu ubicacion para ver gente cercana");
        }
        double radius = clampRadius(radiusKm);
        String interest = normalizeTag(interestFilter);
        String plan = normalizeTag(planFilter);
        Geo.BoundingBox box = Geo.box(me.getLatitude(), me.getLongitude(), radius);

        return users.findInBox(meId, box.minLat(), box.maxLat(), box.minLon(), box.maxLon()).stream()
                .filter(u -> interest == null || u.getInterests().contains(interest))
                .filter(u -> plan == null || u.getPlans().contains(plan))
                .map(u -> toNearby(me, u))
                .filter(n -> n.distanceKm() <= radius)
                .sorted(Comparator.comparingInt(NearbyUser::score).reversed()
                        .thenComparingDouble(NearbyUser::distanceKm))
                .limit(100)
                .map(UserService::roundDistance)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TagCount> popularInterests() {
        return toTagCounts(users.popularInterests(PageRequest.of(0, 30)));
    }

    @Transactional(readOnly = true)
    public List<TagCount> popularPlans() {
        return toTagCounts(users.popularPlans(PageRequest.of(0, 30)));
    }

    public static double clampRadius(Double radiusKm) {
        if (radiusKm == null || radiusKm <= 0) return DEFAULT_RADIUS_KM;
        return Math.min(radiusKm, MAX_RADIUS_KM);
    }

    private static NearbyUser toNearby(UserProfile me, UserProfile u) {
        double d = Geo.distanceKm(me.getLatitude(), me.getLongitude(), u.getLatitude(), u.getLongitude());
        List<String> sharedInterests = u.getInterests().stream().filter(me.getInterests()::contains).sorted().toList();
        List<String> sharedPlans = u.getPlans().stream().filter(me.getPlans()::contains).sorted().toList();
        return new NearbyUser(u.getId(), u.getDisplayName(), u.getBio(), u.getAge(), u.getCity(),
                UserDtos.sorted(u.getInterests()), UserDtos.sorted(u.getPlans()), sharedInterests, sharedPlans,
                sharedInterests.size() + sharedPlans.size(), d);
    }

    private static NearbyUser roundDistance(NearbyUser n) {
        return new NearbyUser(n.id(), n.displayName(), n.bio(), n.age(), n.city(), n.interests(), n.plans(),
                n.sharedInterests(), n.sharedPlans(), n.score(), Geo.roundKm(n.distanceKm()));
    }

    private static List<TagCount> toTagCounts(List<Object[]> rows) {
        return rows.stream().map(r -> new TagCount((String) r[0], ((Number) r[1]).longValue())).toList();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
