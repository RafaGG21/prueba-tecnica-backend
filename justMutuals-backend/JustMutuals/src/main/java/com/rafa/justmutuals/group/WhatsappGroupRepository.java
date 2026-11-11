package com.rafa.justmutuals.group;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WhatsappGroupRepository extends JpaRepository<WhatsappGroup, UUID> {

    boolean existsByInviteLink(String inviteLink);

    @Query("""
            select g from WhatsappGroup g join fetch g.owner
            where (:interest is null or g.interest = :interest)
              and (:q is null or lower(g.name) like :q or lower(g.description) like :q
                   or lower(g.city) like :q or g.interest like :q)
            order by g.createdAt desc
            """)
    List<WhatsappGroup> search(@Param("interest") String interest, @Param("q") String likePattern);
}
