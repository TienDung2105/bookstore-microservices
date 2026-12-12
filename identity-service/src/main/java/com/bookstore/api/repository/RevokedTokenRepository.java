package com.bookstore.api.repository;

import com.bookstore.api.domain.entity.RevokedTokenEntity;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RevokedTokenRepository extends JpaRepository<RevokedTokenEntity, String> {

    void deleteByExpiresAtBefore(Instant instant);

    @Modifying
    @Query(value = "insert into revoked_tokens (token_id, expires_at, revoked_at) "
            + "values (:tokenId, :expiresAt, current_timestamp) "
            + "on conflict (token_id) do nothing", nativeQuery = true)
    int revokeIfAbsent(@Param("tokenId") String tokenId, @Param("expiresAt") Instant expiresAt);
}
