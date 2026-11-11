package com.rafa.justmutuals.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            select u from UserProfile u
            where u.id <> :excludeId
              and u.latitude between :minLat and :maxLat
              and u.longitude between :minLon and :maxLon
            """)
    List<UserProfile> findInBox(@Param("excludeId") UUID excludeId,
                                @Param("minLat") double minLat, @Param("maxLat") double maxLat,
                                @Param("minLon") double minLon, @Param("maxLon") double maxLon);

    @Query("""
            select i, count(u) from UserProfile u join u.interests i
            group by i order by count(u) desc
            """)
    List<Object[]> popularInterests(Pageable pageable);

    @Query("""
            select p, count(u) from UserProfile u join u.plans p
            group by p order by count(u) desc
            """)
    List<Object[]> popularPlans(Pageable pageable);
}
