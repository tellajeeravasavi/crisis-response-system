package com.project.crisisresponse.auth;

import com.project.crisisresponse.auth.dto.AuthResponse;
import com.project.crisisresponse.auth.dto.ForgotPasswordRequest;
import com.project.crisisresponse.auth.dto.LoginInitiationResponse;
import com.project.crisisresponse.auth.dto.LoginRequest;
import com.project.crisisresponse.auth.dto.MessageResponse;
import com.project.crisisresponse.auth.dto.RegisterRequest;
import com.project.crisisresponse.auth.dto.ResendOtpRequest;
import com.project.crisisresponse.auth.dto.ResetPasswordRequest;
import com.project.crisisresponse.auth.dto.VerifyEmailRequest;
import com.project.crisisresponse.auth.dto.VerifyOtpRequest;
import com.project.crisisresponse.auth.dto.VerifyResetOtpRequest;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.config.OpenApiConfig;
import com.project.crisisresponse.user.UserService;
import com.project.crisisresponse.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final UserService userService;

    public AuthController(AuthService authService,
                          PasswordResetService passwordResetService,
                          UserService userService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user (initiates email verification OTP)")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify account email address using the 6-digit OTP code")
    public MessageResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        return authService.verifyEmail(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate credentials and dispatch 2FA OTP code to user email")
    public LoginInitiationResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping({"/verify-login-otp", "/verify-otp"})
    @Operation(summary = "Verify 2FA 6-digit OTP code and receive authenticated JWT token")
    public AuthResponse verifyLoginOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return authService.verifyLoginOtp(request);
    }

    @PostMapping({"/resend-login-otp", "/resend-otp"})
    @Operation(summary = "Resend a fresh 2FA OTP code to the registered email")
    public LoginInitiationResponse resendLoginOtp(@Valid @RequestBody ResendOtpRequest request) {
        return authService.resendLoginOtp(request);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a 6-digit password reset verification code")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return passwordResetService.forgotPassword(request);
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Verify 6-digit password reset OTP before submitting new password")
    public MessageResponse verifyResetOtp(@Valid @RequestBody VerifyResetOtpRequest request) {
        return passwordResetService.verifyResetOtp(request);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset account password using verified 6-digit OTP")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return passwordResetService.resetPassword(request);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
    @Operation(summary = "Get current authenticated user profile")
    public UserResponse me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return userService.getById(principal.getId());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
    @Operation(summary = "Log out (client discards the token; event is audited)")
    public void logout() {
        authService.logout();
    }
}
