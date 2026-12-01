package com.coworkspace.auth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    Optional<UserToken> findByTokenHashAndType(String tokenHash, TokenType type);

    /** Rend inutilisables les liens encore valides d'un utilisateur (seul le dernier envoyé fonctionne). */
    @Modifying
    @Query("""
            update UserToken t set t.usedAt = :now
            where t.user.id = :userId and t.type = :type and t.usedAt is null
            """)
    void invalidateActiveTokens(@Param("userId") Long userId, @Param("type") TokenType type, @Param("now") Instant now);
}
