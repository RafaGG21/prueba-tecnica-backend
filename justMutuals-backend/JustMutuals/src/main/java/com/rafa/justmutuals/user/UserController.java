package com.rafa.justmutuals.user;

import com.rafa.justmutuals.security.AuthenticatedUser;
import com.rafa.justmutuals.user.UserDtos.LocationRequest;
import com.rafa.justmutuals.user.UserDtos.MyProfile;
import com.rafa.justmutuals.user.UserDtos.NearbyUser;
import com.rafa.justmutuals.user.UserDtos.PublicProfile;
import com.rafa.justmutuals.user.UserDtos.TagCount;
import com.rafa.justmutuals.user.UserDtos.UpdateProfileRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public MyProfile me(@AuthenticationPrincipal AuthenticatedUser me) {
        return service.me(me.id());
    }

    @PutMapping("/me")
    public MyProfile update(@AuthenticationPrincipal AuthenticatedUser me,
                            @Valid @RequestBody UpdateProfileRequest req) {
        return service.update(me.id(), req);
    }

    @PutMapping("/me/location")
    public MyProfile location(@AuthenticationPrincipal AuthenticatedUser me,
                              @Valid @RequestBody LocationRequest req) {
        return service.updateLocation(me.id(), req.latitude(), req.longitude());
    }

    @GetMapping("/nearby")
    public List<NearbyUser> nearby(@AuthenticationPrincipal AuthenticatedUser me,
                                   @RequestParam(required = false) Double radiusKm,
                                   @RequestParam(required = false) String interest,
                                   @RequestParam(required = false) String plan) {
        return service.nearby(me.id(), radiusKm, interest, plan);
    }

    @GetMapping("/interests/popular")
    public List<TagCount> popularInterests() {
        return service.popularInterests();
    }

    @GetMapping("/plans/popular")
    public List<TagCount> popularPlans() {
        return service.popularPlans();
    }

    @GetMapping("/{id}")
    public PublicProfile profile(@PathVariable UUID id) {
        return service.publicProfile(id);
    }
}
