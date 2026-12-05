package com.project.crisisresponse.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.project.crisisresponse.IntegrationTestBase;
import com.project.crisisresponse.auth.entity.EmailOtp;
import com.project.crisisresponse.auth.entity.OtpPurpose;
import com.project.crisisresponse.auth.repository.EmailOtpRepository;
import com.project.crisisresponse.user.Role;
import com.project.crisisresponse.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    @MockBean
    private EmailService emailService;

    @Autowired
    private EmailOtpRepository emailOtpRepository;

    @BeforeEach
    void setupMocks() {
        reset(emailService);
        doNothing().when(emailService).sendEmailVerificationOtp(anyString(), anyString());
        doNothing().when(emailService).sendLogin2faOtp(anyString(), anyString());
        doNothing().when(emailService).sendPasswordResetOtp(anyString(), anyString());
        doNothing().when(emailService).sendPasswordChangedNotification(anyString());
    }

    private Map<String, Object> registration(String email, String password) {
        return Map.of("fullName", "Asha Rao", "email", email, "password", password);
    }

    // 1. Successful registration
    @Test
    void testSuccessfulRegistration() throws Exception {
        String email = uniqueEmail();

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(registration(email, PASSWORD))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.roles[0]").value("VIEWER"))
                .andExpect(jsonPath("$.emailVerified").value(false))
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmail(email).orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2").isNotEqualTo(PASSWORD);

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendEmailVerificationOtp(eq(email), codeCaptor.capture());
        assertThat(codeCaptor.getValue()).hasSize(6);
    }

    // 2. Invalid email formats
    @Test
    void testInvalidEmailFormats() throws Exception {
        List<String> invalidEmails = List.of(
                "abc.mail",
                "abc@",
                "@gmail.com",
                "abc@gmail",
                "abc..gmail@gmail.com",
                "abc test@example.com"
        );

        for (String invalid : invalidEmails) {
            mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(json(registration(invalid, PASSWORD))))
                    .andExpect(status().isBadRequest());
        }
    }

    // 3. Duplicate email registration
    @Test
    void testDuplicateEmailRegistration() throws Exception {
        String email = uniqueEmail();
        User verifiedUser = new User(email, passwordEncoder.encode(PASSWORD), "Verified User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(verifiedUser);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(registration(email.toUpperCase(), PASSWORD))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    // 4. Incorrect password
    @Test
    void testIncorrectPassword() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "WrongPass1!"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    // 5. Correct password with OTP required
    @Test
    void testCorrectPasswordWithOtpRequired() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.require_otp").value(true))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.token").doesNotExist()); // No JWT token issued before OTP verification!

        verify(emailService).sendLogin2faOtp(eq(email), anyString());
    }

    // 6. Successful OTP verification & JWT generation
    @Test
    void testSuccessfulOtpVerificationAndJwtGeneration() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        // Initiate login
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendLogin2faOtp(eq(email), otpCaptor.capture());
        String code = otpCaptor.getValue();

        // Verify login OTP
        MvcResult result = mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", code))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andReturn();

        String token = body(result).get("token").asText();

        // Test token on protected endpoint
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    // 7. Incorrect OTP
    @Test
    void testIncorrectOtp() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", PASSWORD))));

        mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", "000000"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.code").exists());
    }

    // 8. Expired OTP
    @Test
    void testExpiredOtp() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", PASSWORD))));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendLogin2faOtp(eq(email), otpCaptor.capture());
        String code = otpCaptor.getValue();

        // Force OTP expiration in DB
        EmailOtp otp = emailOtpRepository.findTopByUserAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user, OtpPurpose.LOGIN_2FA).orElseThrow();
        otp.setExpiresAt(Instant.now().minusSeconds(60));
        emailOtpRepository.save(otp);

        mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", code))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.code").value("Verification code has expired. Please request a fresh code."));
    }

    // 9. Reused OTP
    @Test
    void testReusedOtp() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", PASSWORD))));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendLogin2faOtp(eq(email), otpCaptor.capture());
        String code = otpCaptor.getValue();

        // First verification succeeds
        mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", code))))
                .andExpect(status().isOk());

        // Reusing the same code must fail
        mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", code))))
                .andExpect(status().isBadRequest());
    }

    // 10. Resend cooldown
    @Test
    void testResendCooldown() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", PASSWORD))));

        // Requesting resend immediately within 45s cooldown must fail
        mockMvc.perform(post("/api/auth/resend-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.cooldown").exists());
    }

    // 11. Maximum OTP attempts
    @Test
    void testMaximumOtpAttempts() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", PASSWORD))));

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                    .content(json(Map.of("email", email, "code", "111111"))));
        }

        // 6th attempt must indicate code invalidated
        mockMvc.perform(post("/api/auth/verify-login-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", "111111"))))
                .andExpect(status().isBadRequest());
    }

    // 12. Forgot password with valid email
    @Test
    void testForgotPasswordWithValidEmail() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If an account exists for this email, password reset instructions with a verification code have been sent."));

        verify(emailService).sendPasswordResetOtp(eq(email), anyString());
    }

    // 13. Forgot password with unknown email (no user enumeration)
    @Test
    void testForgotPasswordWithUnknownEmail() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "nonexistent@test.local"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If an account exists for this email, password reset instructions with a verification code have been sent."));
    }

    // 14. Successful password reset & 17. Login using new password
    @Test
    void testSuccessfulPasswordResetAndLoginWithNewPassword() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        // Request reset code
        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email))));

        ArgumentCaptor<String> resetCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtp(eq(email), resetCaptor.capture());
        String code = resetCaptor.getValue();

        // Verify reset code
        mockMvc.perform(post("/api/auth/verify-reset-otp").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "code", code))))
                .andExpect(status().isOk());

        String newPassword = "BrandNewPassword@2026";

        // Reset password
        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "email", email,
                                "code", code,
                                "newPassword", newPassword,
                                "confirmPassword", newPassword
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        verify(emailService).sendPasswordChangedNotification(eq(email));

        // Old password fails
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isUnauthorized());

        // New password initiates 2FA successfully
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", newPassword))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.require_otp").value(true));
    }

    // 15. Password mismatch during reset
    @Test
    void testPasswordMismatch() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email))));

        ArgumentCaptor<String> resetCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtp(eq(email), resetCaptor.capture());
        String code = resetCaptor.getValue();

        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "email", email,
                                "code", code,
                                "newPassword", "ValidPassword@123",
                                "confirmPassword", "DifferentPassword@123"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.confirmPassword").exists());
    }

    // 16. Weak password rejected
    @Test
    void testWeakPassword() throws Exception {
        String email = uniqueEmail();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Active User", java.util.Set.of(Role.VIEWER), true);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email))));

        ArgumentCaptor<String> resetCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtp(eq(email), resetCaptor.capture());
        String code = resetCaptor.getValue();

        // Missing special character
        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "email", email,
                                "code", code,
                                "newPassword", "NoSpecialChar1",
                                "confirmPassword", "NoSpecialChar1"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.password").exists());
    }

    // 19. Role-based access control
    @Test
    void testRoleBasedAccessControl() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(get("/api/users").header("Authorization", bearerFor(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
