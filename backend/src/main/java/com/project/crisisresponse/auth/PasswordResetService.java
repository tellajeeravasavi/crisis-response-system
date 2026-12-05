package com.project.crisisresponse.auth;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.dto.ForgotPasswordRequest;
import com.project.crisisresponse.auth.dto.MessageResponse;
import com.project.crisisresponse.auth.dto.ResetPasswordRequest;
import com.project.crisisresponse.auth.dto.VerifyResetOtpRequest;
import com.project.crisisresponse.auth.entity.OtpPurpose;
import com.project.crisisresponse.auth.security.EmailValidator;
import com.project.crisisresponse.auth.security.PasswordValidator;
import com.project.crisisresponse.exception.InvalidRequestException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public PasswordResetService(UserRepository userRepository,
                                OtpService otpService,
                                EmailService emailService,
                                PasswordEncoder passwordEncoder,
                                AuditService auditService) {
        this.userRepository = userRepository;
        this.otpService = otpService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /**
     * Initiates password reset by generating a secure 6-digit OTP and sending it via email.
     * Prevents user enumeration by returning the identical response even if the email does not exist.
     */
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.isEnabled()) {
                otpService.generateAndSendOtp(user, OtpPurpose.PASSWORD_RESET);
                auditService.recordFor(user.getId(), email, AuditAction.PASSWORD_RESET_REQUESTED,
                        "User", user.getId(), "Password reset verification code requested");
            } else {
                log.warn("Password reset requested for disabled account: {}", email);
            }
        } else {
            log.info("Password reset requested for non-existent email (enumeration prevented): {}", email);
        }

        return new MessageResponse("If an account exists for this email, password reset instructions with a verification code have been sent.");
    }

    /**
     * Verifies the 6-digit reset OTP without consuming it, confirming authorization to change password.
     */
    @Transactional
    public MessageResponse verifyResetOtp(VerifyResetOtpRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("email", "Invalid password reset request."));

        otpService.verifyOtpWithoutConsuming(user, OtpPurpose.PASSWORD_RESET, request.code());

        return new MessageResponse("Verification code confirmed. You may now enter your new password.");
    }

    /**
     * Validates matching passwords, checks password complexity, verifies and consumes the reset OTP,
     * updates the user's password hash in PostgreSQL, and dispatches a confirmation email.
     */
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new InvalidRequestException("confirmPassword", "New password and confirmation password do not match.");
        }

        PasswordValidator.validate(request.newPassword());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!user.isEnabled()) {
            throw new InvalidRequestException("email", "This account has been disabled. Please contact an administrator.");
        }

        // Prevent reusing current password
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new InvalidRequestException("newPassword", "New password cannot be the same as your current password.");
        }

        // Verify and consume the OTP atomically
        otpService.verifyOtp(user, OtpPurpose.PASSWORD_RESET, request.code());

        // Invalidate any other pending reset OTPs
        otpService.invalidateOtps(user, OtpPurpose.PASSWORD_RESET);

        // Update password hash
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // Notify user of security change
        emailService.sendPasswordChangedNotification(user.getEmail());

        auditService.recordFor(user.getId(), email, AuditAction.PASSWORD_RESET_COMPLETED,
                "User", user.getId(), "Password successfully reset using verified email OTP");

        return new MessageResponse("Password has been successfully reset. Please sign in with your new credentials.");
    }
}
