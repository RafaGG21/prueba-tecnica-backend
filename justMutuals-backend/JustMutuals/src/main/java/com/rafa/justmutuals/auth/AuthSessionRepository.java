package com.rafa.justmutuals.auth;

import com.rafa.justmutuals.user.UserProfile;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    @Query("select s from AuthSession s join fetch s.user where s.tokenHash = :hash and s.expiresAt > :now")
    Optional<AuthSession> findActiveWithUser(@Param("hash") String tokenHash, @Param("now") Instant now);

    @Transactional
    @Modifying
    @Query("delete from AuthSession s where s.tokenHash = :hash")
    int deleteByTokenHash(@Param("hash") String tokenHash);

    @Transactional
    @Modifying
    @Query("delete from AuthSession s where s.user = :user or s.expiresAt < :now")
    int deleteByUserOrExpired(@Param("user") UserProfile user, @Param("now") Instant now);
}
