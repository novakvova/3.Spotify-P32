package org.example.repositories;

import jakarta.persistence.LockModeType;
import org.example.entities.OAuthHandoffEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface IOAuthHandoffRepository extends JpaRepository<OAuthHandoffEntity, Long> {

    Optional<OAuthHandoffEntity> findByCodeHash(String codeHash);

    /**
     * Блокує рядок на час транзакції, щоб два паралельні запити не могли
     * використати один і той самий одноразовий код двічі.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from OAuthHandoffEntity h where h.codeHash = :codeHash")
    Optional<OAuthHandoffEntity> findByCodeHashForUpdate(@Param("codeHash") String codeHash);

    @Modifying
    @Query("delete from OAuthHandoffEntity h where h.expiresAt < :cutoff")
    int deleteExpired(@Param("cutoff") Instant cutoff);
}
