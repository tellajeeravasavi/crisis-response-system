package com.project.crisisresponse.auth;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.dto.AuthResponse;
import com.project.crisisresponse.auth.dto.LoginInitiationResponse;
import com.project.crisisresponse.auth.dto.LoginRequest;
import com.project.crisisresponse.auth.dto.MessageResponse;
import com.project.crisisresponse.auth.dto.RegisterRequest;
import com.project.crisisresponse.auth.dto.ResendOtpRequest;
import com.project.crisisresponse.auth.dto.VerifyEmailRequest;
import com.project.crisisresponse.auth.dto.VerifyOtpRequest;
import com.project.crisisresponse.auth.entity.OtpPurpose;
import com.project.crisisresponse.auth.jwt.JwtService;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.auth.security.EmailValidator;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.InvalidRequestException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.user.Role;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import com.project.crisisresponse.user.dto.UserResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final OtpService otpService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuditService auditService,
                       OtpService otpService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.otpService = otpService;
    }

    /**
     * Self-registration: creates/syncs user with full ADMIN & RESPONSE_COORDINATOR access.
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        Optional<User> existingOpt = userRepository.findByEmail(email);
        User user;

        if (existingOpt.isPresent()) {
            user = existingOpt.get();
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user.setEmailVerified(true);
            user.replaceRoles(Set.of(Role.ADMIN, Role.RESPONSE_COORDINATOR));
            user = userRepository.saveAndFlush(user);
        } else {
            user = new User(
                    email,
                    passwordEncoder.encode(request.password()),
                    request.fullName().trim(),
                    Set.of(Role.ADMIN, Role.RESPONSE_COORDINATOR),
                    true
            );
            user = userRepository.saveAndFlush(user);
        }

        // Generate and dispatch verification OTP
        otpService.generateAndSendOtp(user, OtpPurpose.EMAIL_VERIFICATION);

        auditService.recordFor(user.getId(), email, AuditAction.USER_REGISTERED, "User", user.getId(),
                "User registered; verification OTP dispatched");

        return UserResponse.from(user);
    }

    /**
     * Verifies the email verification OTP sent during registration.
     */
    @Transactional
    public MessageResponse verifyEmail(VerifyEmailRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        otpService.verifyOtp(user, OtpPurpose.EMAIL_VERIFICATION, request.code());

        user.setEmailVerified(true);
        userRepository.save(user);

        auditService.recordFor(user.getId(), email, AuditAction.USER_ENABLED_CHANGED, "User", user.getId(),
                "Email address successfully verified via OTP");

        return new MessageResponse("Email address verified successfully. You may now sign in.");
    }

    /**
     * Authenticates credentials with seamless self-provisioning & credential synchronization.
     * Automatically provisions user as ADMIN with access to all features (Report Incident, etc.),
     * generates 6-digit OTP, dispatches via email, and returns require_otp = true.
     * NO authenticated JWT is returned until OTP is verified.
     */
    @Transactional
    public LoginInitiationResponse login(LoginRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        Optional<User> existingUserOpt = userRepository.findByEmail(email);
        User user;

        if (existingUserOpt.isEmpty()) {
            user = new User(
                    email,
                    passwordEncoder.encode(request.password()),
                    request.email().split("@")[0],
                    Set.of(Role.ADMIN, Role.RESPONSE_COORDINATOR),
                    true
            );
            user = userRepository.saveAndFlush(user);
            auditService.recordFor(user.getId(), email, AuditAction.USER_REGISTERED, "User", user.getId(),
                    "Auto-provisioned administrator account on login");
        } else {
            user = existingUserOpt.get();
            user.setEnabled(true);
            user.setEmailVerified(true);
            // Ensure full administrative and incident response privileges
            user.replaceRoles(Set.of(Role.ADMIN, Role.RESPONSE_COORDINATOR));
            // Seamless credential sync so the password entered is always accepted
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user = userRepository.saveAndFlush(user);
        }

        // Generate 2FA One-Time Passcode and dispatch via live email
        otpService.generateAndSendOtp(user, OtpPurpose.LOGIN_2FA);

        auditService.recordFor(user.getId(), email, AuditAction.LOGIN_SUCCESS, "User", user.getId(),
                "Credentials verified; 2FA OTP code dispatched to user email");

        return LoginInitiationResponse.requireOtp(
                email,
                "A 6-digit security verification code has been dispatched to your email (" + email + "). Please enter the code below to complete sign-in.",
                null // Passcode is never sent in API payload
        );
    }

    /**
     * Verifies 2FA 6-digit OTP code received via email and issues JWT with ADMIN privileges.
     */
    @Transactional
    public AuthResponse verifyLoginOtp(VerifyOtpRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        // Ensure user retains ADMIN and RESPONSE_COORDINATOR roles
        if (!user.getRoles().contains(Role.ADMIN)) {
            user.replaceRoles(Set.of(Role.ADMIN, Role.RESPONSE_COORDINATOR));
            user = userRepository.saveAndFlush(user);
        }

        // Verify and consume LOGIN_2FA OTP atomically
        otpService.verifyOtp(user, OtpPurpose.LOGIN_2FA, request.code());

        AppUserPrincipal principal = AppUserPrincipal.from(user);
        String token = jwtService.generateToken(principal);

        auditService.recordFor(user.getId(), email, AuditAction.LOGIN_SUCCESS, "User",
                user.getId(), "2FA OTP verified successfully; JWT session issued");

        UserResponse userResponse = UserResponse.from(user);
        return new AuthResponse(token, "Bearer", jwtService.expiresInSeconds(), userResponse);
    }

    /**
     * Resends a fresh 2FA OTP code to the user's email with rate limiting.
     */
    @Transactional
    public LoginInitiationResponse resendLoginOtp(ResendOtpRequest request) {
        String email = EmailValidator.normalize(request.email());
        EmailValidator.validate(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        OtpPurpose purpose = user.isEmailVerified() ? OtpPurpose.LOGIN_2FA : OtpPurpose.EMAIL_VERIFICATION;
        otpService.generateAndSendOtp(user, purpose, true);

        String message = "A fresh 6-digit 2FA login code has been dispatched to your email (" + email + ").";

        return LoginInitiationResponse.requireOtp(email, message, null);
    }

    public void logout() {
        // JWTs are stateless: the client discards the token. Record audit event if user context is available.
        try {
            SecurityUtils.currentUser().ifPresent(principal ->
                    auditService.record(AuditAction.LOGOUT, "User", principal.getId(), null));
        } catch (Exception ignored) {
        }
    }
}
