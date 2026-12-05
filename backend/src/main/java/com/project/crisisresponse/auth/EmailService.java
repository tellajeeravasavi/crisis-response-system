package com.project.crisisresponse.auth;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:${mail.username:${MAIL_USERNAME:}}}")
    private String fromEmail;

    @Value("${spring.mail.password:${mail.password:${MAIL_PASSWORD:}}}")
    private String mailPassword;

    @Value("${mail.from:${MAIL_FROM:${spring.mail.username:${MAIL_USERNAME:}}}}")
    private String customFrom;

    public boolean isMailConfigured() {
        return mailSender != null
                && fromEmail != null && !fromEmail.isBlank()
                && mailPassword != null && !mailPassword.isBlank();
    }

    public void sendEmailVerificationOtp(String recipientEmail, String otpCode) {
        String subject = "[CrisisHub] Verify Your Email Address";
        String htmlContent = buildOtpTemplate(
                "Verify Your Email Address",
                "Welcome to CrisisHub Disaster Response System. Please verify your email ownership to activate your emergency operator account.",
                otpCode,
                "5 Minutes",
                "If you did not request this registration, please disregard this email."
        );
        sendHtmlEmail(recipientEmail, subject, htmlContent, "Email Verification OTP");
    }

    public void sendLogin2faOtp(String recipientEmail, String otpCode) {
        String subject = "[CrisisHub Security] Your 2FA Login Verification Code";
        String htmlContent = buildOtpTemplate(
                "Two-Factor Authentication (2FA)",
                "A login attempt was initiated for your CrisisHub disaster management account. Enter the 6-digit verification code below to complete authentication.",
                otpCode,
                "5 Minutes",
                "If you did not initiate this login request, change your password immediately and alert the security commander."
        );
        sendHtmlEmail(recipientEmail, subject, htmlContent, "Login 2FA OTP");
    }

    public void sendPasswordResetOtp(String recipientEmail, String otpCode) {
        String subject = "[CrisisHub Security] Password Reset Verification Code";
        String htmlContent = buildOtpTemplate(
                "Password Reset Request",
                "A password reset request was received for your account. Enter the one-time verification code below to authorize setting a new password.",
                otpCode,
                "5 Minutes",
                "If you did not request a password reset, you can safely ignore this email. Your current password remains secure."
        );
        sendHtmlEmail(recipientEmail, subject, htmlContent, "Password Reset OTP");
    }

    public void sendPasswordChangedNotification(String recipientEmail) {
        String subject = "[CrisisHub Security Alert] Your Password Has Been Changed";
        String timestamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
                .withZone(ZoneId.of("UTC"))
                .format(Instant.now());

        String htmlContent = String.format("""
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Security Alert</title>
                </head>
                <body style="margin: 0; padding: 0; background-color: #0f172a; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #e2e8f0;">
                  <table width="100%%" border="0" cellspacing="0" cellpadding="0" style="background-color: #0f172a; padding: 30px 15px;">
                    <tr>
                      <td align="center">
                        <table width="100%%" max-width="560px" style="max-width: 560px; background-color: #1e293b; border-radius: 12px; border: 1px solid #334155; overflow: hidden; box-shadow: 0 10px 25px rgba(0,0,0,0.5);">
                          <tr>
                            <td style="background: linear-gradient(135deg, #0284c7, #2563eb); padding: 24px 32px; text-align: left;">
                              <div style="font-size: 11px; font-weight: 700; letter-spacing: 2px; text-transform: uppercase; color: #bae6fd;">DISASTER RESPONSE NETWORK</div>
                              <h1 style="margin: 6px 0 0 0; font-size: 22px; font-weight: 700; color: #ffffff;">Password Changed Successfully</h1>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding: 32px;">
                              <p style="margin: 0 0 16px 0; font-size: 15px; line-height: 1.6; color: #cbd5e1;">
                                Hello,
                              </p>
                              <p style="margin: 0 0 20px 0; font-size: 15px; line-height: 1.6; color: #cbd5e1;">
                                The password for your CrisisHub Command account (<strong style="color: #ffffff;">%s</strong>) was successfully reset on <strong>%s</strong>.
                              </p>
                              <div style="background-color: #0f172a; border-left: 4px solid #10b981; padding: 16px; border-radius: 6px; margin-bottom: 24px;">
                                <div style="font-weight: 600; color: #34d399; font-size: 14px; margin-bottom: 4px;">Account Status: Secure</div>
                                <div style="font-size: 13px; color: #94a3b8;">All previous password-reset sessions and temporary tokens have been revoked.</div>
                              </div>
                              <div style="background-color: #451a03; border: 1px solid #78350f; padding: 14px 18px; border-radius: 6px; margin-bottom: 24px;">
                                <div style="font-size: 13px; color: #fde68a; line-height: 1.5;">
                                  <strong>Did not make this change?</strong> Please contact your crisis team incident commander or system administrator immediately to freeze this account.
                                </div>
                              </div>
                              <p style="margin: 0; font-size: 13px; color: #64748b;">
                                Thank you,<br>CrisisHub Incident Command Security
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """, recipientEmail, timestamp);

        sendHtmlEmail(recipientEmail, subject, htmlContent, "Password Changed Alert");
    }

    private void sendHtmlEmail(String recipientEmail, String subject, String htmlContent, String purposeDesc) {
        if (!isMailConfigured()) {
            log.warn("SMTP configuration absent or incomplete; live email for [{}] to {} suppressed.", purposeDesc, recipientEmail);
            return;
        }

        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

                String sender = (customFrom != null && !customFrom.isBlank()) ? customFrom : fromEmail;
                helper.setFrom(sender, "CrisisHub Command Center");
                helper.setTo(recipientEmail);
                helper.setSubject(subject);
                helper.setText(htmlContent, true);

                mailSender.send(message);
                log.info("Dispatched live [{}] email to {}", purposeDesc, recipientEmail);
            } catch (Exception ex) {
                log.error("Failed to transmit [{}] email to {}: {}", purposeDesc, recipientEmail, ex.getMessage());
            }
        });
    }

    private String buildOtpTemplate(String title, String description, String otpCode, String validity, String disclaimer) {
        return String.format("""
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>%s</title>
                </head>
                <body style="margin: 0; padding: 0; background-color: #0b1120; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #f1f5f9;">
                  <table width="100%%" border="0" cellspacing="0" cellpadding="0" style="background-color: #0b1120; padding: 32px 16px;">
                    <tr>
                      <td align="center">
                        <table width="100%%" style="max-width: 540px; background-color: #1e293b; border-radius: 14px; border: 1px solid #334155; overflow: hidden; box-shadow: 0 20px 40px rgba(0, 0, 0, 0.6);">
                          <!-- Header -->
                          <tr>
                            <td style="background: linear-gradient(135deg, #0284c7, #2563eb); padding: 26px 32px; text-align: left;">
                              <div style="font-size: 11px; font-weight: 800; letter-spacing: 2.5px; text-transform: uppercase; color: #bae6fd;">CRISISHUB COMMAND CENTER</div>
                              <h1 style="margin: 6px 0 0 0; font-size: 22px; font-weight: 700; color: #ffffff;">%s</h1>
                            </td>
                          </tr>
                          <!-- Body -->
                          <tr>
                            <td style="padding: 32px;">
                              <p style="margin: 0 0 16px 0; font-size: 15px; line-height: 1.6; color: #cbd5e1;">
                                %s
                              </p>
                              <div style="text-align: center; margin: 30px 0;">
                                <div style="display: inline-block; background-color: #0f172a; border: 2px solid #38bdf8; border-radius: 12px; padding: 18px 36px; box-shadow: 0 4px 14px rgba(56, 189, 248, 0.25);">
                                  <div style="font-size: 11px; font-weight: 700; letter-spacing: 2px; text-transform: uppercase; color: #94a3b8; margin-bottom: 6px;">ONE-TIME SECURITY CODE</div>
                                  <div style="font-size: 34px; font-weight: 800; letter-spacing: 10px; color: #38bdf8; font-family: 'SF Mono', Monaco, Consolas, 'Courier New', monospace;">%s</div>
                                </div>
                              </div>
                              <table width="100%%" style="background-color: #0f172a; border-radius: 8px; border: 1px solid #334155; margin-bottom: 24px; padding: 12px 16px;">
                                <tr>
                                  <td style="font-size: 13px; color: #94a3b8;">
                                    ⏱ <strong>Validity:</strong> %s &nbsp;|&nbsp; 🔒 <strong>Security:</strong> Single-Use
                                  </td>
                                </tr>
                              </table>
                              <p style="margin: 0 0 12px 0; font-size: 13px; line-height: 1.5; color: #94a3b8;">
                                %s
                              </p>
                              <p style="margin: 0; font-size: 12px; color: #64748b;">
                                CrisisHub Emergency Response • Automated Security Telemetry
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """, title, title, description, otpCode, validity, disclaimer);
    }
}
