package com.aarah.backend.auth.repository;

import com.aarah.backend.auth.entity.OtpCode;
import com.aarah.backend.auth.enums.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

/**
 * Persistence for {@link OtpCode}.
 */
public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

    /**
     * Deletes any previous OTP rows for the identifier so only the latest applies.
     *
     * @param identifier identifier key (e.g. email)
     */
    @Modifying
    @Query("delete from OtpCode o where o.identifier = :id and o.purpose = :purpose")
    void deleteByIdentifierAndPurpose(@Param("id") String identifier, @Param("purpose") OtpPurpose purpose);

    /**
     * Finds the newest OTP for an identifier.
     *
     * @param identifier identifier key
     * @return latest row if any
     */
    OtpCode findTopByIdentifierAndPurposeOrderByCreatedAtDesc(String identifier, OtpPurpose purpose);

    OtpCode findByIdentifierAndPurpose(String identifier, OtpPurpose purpose);

    @Modifying
    @Query("delete from OtpCode o where o.expiresAt < :now")
    int deleteByExpiresAtBefore(@Param("now") Instant now);
}
