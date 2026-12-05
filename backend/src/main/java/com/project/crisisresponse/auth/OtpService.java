package com.project.crisisresponse.auth;

import com.project.crisisresponse.auth.entity.EmailOtp;
import com.project.crisisresponse.auth.entity.OtpPurpose;
import com.project.crisisresponse.auth.repository.EmailOtpRepository;
import com.project.crisisresponse.exception.InvalidRequestException;
import com.project.crisisresponse.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);

    private static final Duration OTP_VALIDITY = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_RESEND_COUNT = 5;
    private static final long RESEND_COOLDOWN_SECONDS = 45;

    private final EmailOtpRepository emailOtpRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public OtpService(EmailOtpRepository emailOtpRepository,
                      EmailService emailService,
                      PasswordEncoder passwordEncoder) {
        this.emailOtpRepository = emailOtpRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Generates a cryptographically secure 6-digit OTP, stores its BCrypt hash in PostgreSQL,
     * invalidates prior unconsumed OTPs for the same purpose, and dispatches the HTML email.
     */
    @Transactional
    public void generateAndSendOtp(User user, OtpPurpose purpose) {
        generateAndSendOtp(user, purpose, false);
    }

    /**
     * Generates and dispatches OTP, with optional cooldown enforcement (for resend requests).
     */
    @Transactional
    public void generateAndSendOtp(User user, OtpPurpose purpose, boolean enforceCooldown) {
        Instant now = Instant.now();

        // Check if there is an active OTP to enforce rate limiting / cooldown
        Optional<EmailOtp> existingOpt = emailOtpRepository
                .findTopByUserAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user, purpose);

        int currentResendCount = 0;
        if (existingOpt.isPresent()) {
            EmailOtp existing = existingOpt.get();
            if (!existing.isExpired()) {
                if (enforceCooldown) {
                    long elapsedSeconds = Duration.between(existing.getLastSentAt(), now).getSeconds();
                    if (elapsedSeconds < RESEND_COOLDOWN_SECONDS) {
                        long waitSeconds = RESEND_COOLDOWN_SECONDS - elapsedSeconds;
                        throw new InvalidRequestException("cooldown",
                                String.format("Please wait %d seconds before requesting a new verification code.", waitSeconds));
                    }

                    if (existing.getResendCount() >= MAX_RESEND_COUNT) {
                        throw new InvalidRequestException("resend",
                                "Maximum verification code resend attempts reached. Please wait for the current code to expire.");
                    }
                }
                currentResendCount = existing.getResendCount() + 1;
            }
        }

        // Invalidate previous unconsumed OTPs for this user and purpose
        emailOtpRepository.invalidateActiveOtps(user, purpose, now);

        // Generate cryptographically secure random 6-digit code
        int codeInt = 100_000 + secureRandom.nextInt(900_000);
        String code = String.valueOf(codeInt);

        // Store ONLY the BCrypt hash in the database
        String otpHash = passwordEncoder.encode(code);

        EmailOtp newOtp = new EmailOtp(user, otpHash, purpose, now.plus(OTP_VALIDITY));
        newOtp.setResendCount(currentResendCount);
        newOtp.setLastSentAt(now);
        emailOtpRepository.save(newOtp);

        // Dispatch live HTML email
        switch (purpose) {
            case EMAIL_VERIFICATION -> emailService.sendEmailVerificationOtp(user.getEmail(), code);
            case LOGIN_2FA -> emailService.sendLogin2faOtp(user.getEmail(), code);
            case PASSWORD_RESET -> emailService.sendPasswordResetOtp(user.getEmail(), code);
        }

        log.info("Secure 6-digit OTP generated and dispatched for purpose [{}] to user id [{}]",
                purpose, user.getId());
    }

    /**
     * Verifies the provided 6-digit OTP against the user's active OTP record.
     * Atomically consumes the OTP upon successful verification.
     */
    @Transactional(noRollbackFor = InvalidRequestException.class)
    public boolean verifyOtp(User user, OtpPurpose purpose, String rawCode) {
        if (rawCode == null || rawCode.trim().length() != 6) {
            throw new InvalidRequestException("code", "Verification code must be exactly 6 digits.");
        }

        EmailOtp otp = emailOtpRepository
                .findTopByUserAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user, purpose)
                .orElseThrow(() -> new InvalidRequestException("code",
                        "No active verification code found for this account. Please request a new code."));

        Instant now = Instant.now();

        // 1. Check expiration
        if (otp.isExpired()) {
            otp.setConsumedAt(now);
            emailOtpRepository.save(otp);
            throw new InvalidRequestException("code", "Verification code has expired. Please request a fresh code.");
        }

        // 2. Check maximum attempts
        if (otp.getAttempts() >= MAX_ATTEMPTS) {
            otp.setConsumedAt(now);
            emailOtpRepository.save(otp);
            throw new InvalidRequestException("code",
                    "Too many invalid attempts. This verification code has been invalidated. Please request a new code.");
        }

        // 3. Verify hash using BCrypt
        boolean matches = passwordEncoder.matches(rawCode.trim(), otp.getOtpHash());
        if (!matches) {
            otp.incrementAttempts();
            emailOtpRepository.save(otp);
            int remaining = MAX_ATTEMPTS - otp.getAttempts();
            if (remaining > 0) {
                throw new InvalidRequestException("code",
                        String.format("Invalid verification code. You have %d %s remaining.",
                                remaining, remaining == 1 ? "attempt" : "attempts"));
            } else {
                otp.setConsumedAt(now);
                emailOtpRepository.save(otp);
                throw new InvalidRequestException("code",
                        "Too many invalid attempts. This verification code has been invalidated. Please request a new code.");
            }
        }

        // 4. Mark verified and consumed
        otp.setVerifiedAt(now);
        otp.setConsumedAt(now);
        emailOtpRepository.save(otp);

        log.info("OTP successfully verified and consumed for purpose [{}] for user id [{}]", purpose, user.getId());
        return true;
    }

    /**
     * Verifies the OTP for multi-step workflows (like password reset) without consuming it immediately,
     * but validating attempt count and expiration.
     */
    @Transactional(noRollbackFor = InvalidRequestException.class)
    public boolean verifyOtpWithoutConsuming(User user, OtpPurpose purpose, String rawCode) {
        if (rawCode == null || rawCode.trim().length() != 6) {
            throw new InvalidRequestException("code", "Verification code must be exactly 6 digits.");
        }

        EmailOtp otp = emailOtpRepository
                .findTopByUserAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user, purpose)
                .orElseThrow(() -> new InvalidRequestException("code",
                        "No active verification code found for this account. Please request a new code."));

        Instant now = Instant.now();

        if (otp.isExpired()) {
            otp.setConsumedAt(now);
            emailOtpRepository.save(otp);
            throw new InvalidRequestException("code", "Verification code has expired. Please request a fresh code.");
        }

        if (otp.getAttempts() >= MAX_ATTEMPTS) {
            otp.setConsumedAt(now);
            emailOtpRepository.save(otp);
            throw new InvalidRequestException("code",
                    "Too many invalid attempts. This verification code has been invalidated. Please request a new code.");
        }

        boolean matches = passwordEncoder.matches(rawCode.trim(), otp.getOtpHash());
        if (!matches) {
            otp.incrementAttempts();
            emailOtpRepository.save(otp);
            int remaining = MAX_ATTEMPTS - otp.getAttempts();
            if (remaining > 0) {
                throw new InvalidRequestException("code",
                        String.format("Invalid verification code. You have %d %s remaining.",
                                remaining, remaining == 1 ? "attempt" : "attempts"));
            } else {
                otp.setConsumedAt(now);
                emailOtpRepository.save(otp);
                throw new InvalidRequestException("code",
                        "Too many invalid attempts. This verification code has been invalidated. Please request a new code.");
            }
        }

        otp.setVerifiedAt(now);
        emailOtpRepository.save(otp);
        return true;
    }

    @Transactional
    public void invalidateOtps(User user, OtpPurpose purpose) {
        emailOtpRepository.invalidateActiveOtps(user, purpose, Instant.now());
    }
}
