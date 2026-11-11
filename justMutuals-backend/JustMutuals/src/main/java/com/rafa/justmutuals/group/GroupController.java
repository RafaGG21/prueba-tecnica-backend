package com.rafa.justmutuals.group;

import com.rafa.justmutuals.group.GroupDtos.CreateGroupRequest;
import com.rafa.justmutuals.group.GroupDtos.GroupResponse;
import com.rafa.justmutuals.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groups;

    public GroupController(GroupService groups) {
        this.groups = groups;
    }

    @GetMapping
    public List<GroupResponse> search(@AuthenticationPrincipal AuthenticatedUser me,
                                      @RequestParam(required = false) String interest,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(required = false) Double radiusKm) {
        return groups.search(me.id(), interest, q, radiusKm);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@AuthenticationPrincipal AuthenticatedUser me,
                                @Valid @RequestBody CreateGroupRequest req) {
        return groups.create(me.id(), req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        groups.delete(me.id(), id);
    }
}
