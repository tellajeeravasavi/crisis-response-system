package com.project.crisisresponse.auth.repository;

import com.project.crisisresponse.auth.entity.EmailOtp;
import com.project.crisisresponse.auth.entity.OtpPurpose;
import com.project.crisisresponse.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailOtpRepository extends JpaRepository<EmailOtp, UUID> {

    Optional<EmailOtp> findTopByUserAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(User user, OtpPurpose purpose);

    List<EmailOtp> findByUserAndPurposeAndConsumedAtIsNull(User user, OtpPurpose purpose);

    @Modifying
    @Query("UPDATE EmailOtp o SET o.consumedAt = :now WHERE o.user = :user AND o.purpose = :purpose AND o.consumedAt IS NULL")
    void invalidateActiveOtps(@Param("user") User user, @Param("purpose") OtpPurpose purpose, @Param("now") Instant now);
}
