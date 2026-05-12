package com.admin.adminpanel.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    // ================= GENERIC EMAIL =================
    public void sendEmail(String toEmail, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail); // ✅ important
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);

            mailSender.send(message);

        } catch (Exception e) {
            throw new RuntimeException("Failed to send email: " + e.getMessage());
        }
    }

    // ================= OTP EMAIL =================
    public void sendOtpEmail(String toEmail, String username, String otp) {

        String html = buildTemplate(
                "🔐 OTP Verification",
                "<p>Hello <b>" + username + "</b>,</p>" +
                        "<p>Your OTP code is:</p>" +
                        "<h2 style='color:#2d89ef'>" + otp + "</h2>" +
                        "<p>This OTP is valid for 5 minutes.</p>"
        );

        sendEmail(toEmail, "Your OTP Code", html);
    }

    // ================= WELCOME EMAIL =================
    public void sendWelcomeEmail(String toEmail, String username, String setupLink) {

        String html = buildTemplate(
                "🎉 Welcome to Admin Panel",
                "<p>Hello <b>" + username + "</b>,</p>" +
                        "<p>Your account has been created successfully.</p>" +
                        "<p>Click below to set your password:</p>" +
                        "<a href='" + setupLink + "' style='padding:10px 20px;background:#28a745;color:white;text-decoration:none;border-radius:5px;'>Set Password</a>"
        );

        sendEmail(toEmail, "Set Up Your Account Password", html);
    }


    // ================= PASSWORD RESET EMAIL =================
    public void sendPasswordResetEmail(String toEmail, String resetLink) {

        String html = buildTemplate(
                "🔐 Password Reset",
                "<p>You requested to reset your password.</p>" +

                        "<p>Click the button below to set a new password:</p>" +

                        "<div style='text-align:center;margin:20px 0'>" +
                        "<a href='" + resetLink + "' " +
                        "style='padding:12px 25px;background:#dc3545;color:white;text-decoration:none;border-radius:5px;font-size:16px'>" +
                        "Reset Password</a></div>" +

                        "<p>If button does not work, copy this link:</p>" +
                        "<p style='word-break:break-all;color:#007bff'>" + resetLink + "</p>" +

                        "<p style='margin-top:20px;color:red'><b>⚠ This link will expire soon.</b></p>" +

                        "<p>If you didn’t request this, ignore this email.</p>"
        );

        sendEmail(toEmail, "Reset Your Password", html);
    }
    // ================= COMMON TEMPLATE =================
    private String buildTemplate(String title, String content) {

        return "<div style='font-family:Arial;padding:20px;background:#f4f4f4'>" +
                "<div style='max-width:600px;margin:auto;background:white;padding:20px;border-radius:10px'>" +
                "<h2 style='text-align:center;color:#333'>" + title + "</h2>" +
                "<div style='margin-top:20px;color:#555'>" + content + "</div>" +
                "<hr style='margin-top:30px'>" +
                "<p style='font-size:12px;color:gray;text-align:center'>© Admin Panel</p>" +
                "</div></div>";
    }
    // ================= REGISTRATION EMAIL =================
    public void sendRegistrationEmail(String toEmail, String username, String password, String resetLink) {

        String html = buildTemplate(
                "🎉 Welcome to Admin Panel",
                "<p>Hello <b>" + username + "</b>,</p>" +

                        "<p>Your account has been created successfully.</p>" +

                        "<p><b>🔑 Your Login Password:</b></p>" +
                        "<div style='font-size:22px;font-weight:bold;color:#2d89ef;background:#f1f1f1;padding:10px;border-radius:5px;text-align:center'>"
                        + password + "</div>" +

                        "<p style='margin-top:15px'>👉 You can login using this password.</p>" +

                        "<hr>" +

                        "<p><b>OR</b></p>" +

                        "<p>Click below to set your own password:</p>" +

                        "<div style='text-align:center;margin:20px 0'>" +
                        "<a href='" + resetLink + "' " +
                        "style='padding:12px 25px;background:#28a745;color:white;text-decoration:none;border-radius:5px;font-size:16px'>"
                        + "Set Password</a></div>" +

                        "<p>If button does not work, copy this link:</p>" +
                        "<p style='word-break:break-all;color:#007bff'>" + resetLink + "</p>" +

                        "<p style='margin-top:20px;color:red'><b>⚠ This link will expire soon.</b></p>"
        );

        sendEmail(toEmail, "Your Account Details", html);
    }
}