package com.vti.ordertracking.repository;

import com.vti.ordertracking.entity.PasswordResetToken;
import com.vti.ordertracking.enums.TokenPurpose;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PasswordResetToken t where t.tokenHash = :tokenHash and t.purpose = :purpose")
    Optional<PasswordResetToken> findByTokenHashAndPurposeForUpdate(
            @Param("tokenHash") String tokenHash, @Param("purpose") TokenPurpose purpose);

    @Modifying(flushAutomatically = true)
    @Query("update PasswordResetToken t set t.usedAt = :now, t.updatedAt = :now "
            + "where t.user.id = :userId and t.purpose = :purpose and t.usedAt is null")
    int invalidateAllUnused(@Param("userId") String userId,
                            @Param("purpose") TokenPurpose purpose,
                            @Param("now") LocalDateTime now);
}
