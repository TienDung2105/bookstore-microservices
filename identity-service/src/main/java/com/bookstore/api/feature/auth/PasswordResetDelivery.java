package com.bookstore.api.feature.auth;

import com.bookstore.api.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class PasswordResetDelivery {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetDelivery.class);
    private final JavaMailSender mail;
    private final String from;
    private final boolean demoLog;

    public PasswordResetDelivery(ObjectProvider<JavaMailSender> mail,
                                 @Value("${app.otp.from}") String from,
                                 @Value("${app.otp.demo-log}") boolean demoLog) {
        this.mail = mail.getIfAvailable();
        this.from = from;
        this.demoLog = demoLog;
    }

    public void requireConfigured() {
        if (!demoLog && (mail == null || from.isBlank())) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Kênh gửi mã đặt lại mật khẩu chưa được cấu hình");
        }
    }

    public void send(String email, String code) {
        if (mail != null && !from.isBlank()) {
            var message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject("Mã đặt lại mật khẩu Bookstore");
            message.setText("Mã của bạn là " + code + ". Mã có hiệu lực trong 10 phút.");
            try {
                mail.send(message);
            } catch (MailException ex) {
                log.warn("Không gửi được email khôi phục mật khẩu");
            }
        } else if (demoLog) {
            log.info("Bookstore demo reset code for {}: {}", email, code);
        }
    }
}
