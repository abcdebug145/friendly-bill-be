package com.project.friendly_bill.shared.service;

import com.project.friendly_bill.features.group.entity.Group;
import com.project.friendly_bill.features.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:no-reply@friendlybill.local}")
    private String fromEmail;

    @Value("${app.frontend-base-url:http://localhost:4200}")
    private String frontendBaseUrl;

    public void sendRegisterVerificationEmail(String toEmail, String token) {
        String verifyUrl = frontendBaseUrl + "/verify-email?token=" + token;
        String subject = "[FriendlyBill] Xac minh tai khoan";
        String body = """
                Chao ban,

                Cam on ban da dang ky FriendlyBill.
                Vui long bam vao link ben duoi de kich hoat tai khoan:
                %s

                Link co hieu luc trong 24 gio.
                """.formatted(verifyUrl);

        sendTextEmail(toEmail, subject, body);
    }

    public void sendResetPasswordEmail(String toEmail, String token) {
        String resetUrl = frontendBaseUrl + "/reset-password?token=" + token;
        String subject = "[FriendlyBill] Dat lai mat khau";
        String body = """
                Chao ban,

                FriendlyBill nhan duoc yeu cau dat lai mat khau cho tai khoan cua ban.
                Bam vao link ben duoi de dat mat khau moi:
                %s

                Link co hieu luc trong 15 phut. Neu ban khong yeu cau, vui long bo qua email nay.
                """.formatted(resetUrl);

        sendTextEmail(toEmail, subject, body);
    }

    public void sendGroupInviteEmail(String toEmail, String token, Group group, User inviter) {
        String inviteUrl = frontendBaseUrl + "/dashboard?groupId=" + group.getId() + "&inviteToken=" + token;
        String subject = "[FriendlyBill] Loi moi tham gia nhom " + group.getName();
        String body = """
                Chao ban,

                Ban nhan duoc loi moi tham gia nhom "%s" tren FriendlyBill.
                Nguoi moi: %s (%s)

                Bam vao link de chap nhan loi moi:
                %s

                Link co hieu luc trong 7 ngay.
                """.formatted(group.getName(), inviter.getFullName(), inviter.getEmail(), inviteUrl);

        sendTextEmail(toEmail, subject, body);
    }

    private void sendTextEmail(String toEmail, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception ex) {
            log.error("Cannot send email to {}", toEmail, ex);
        }
    }
}
