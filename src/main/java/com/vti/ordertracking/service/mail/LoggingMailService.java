package com.vti.ordertracking.service.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("!prod")
public class LoggingMailService implements MailService {

    @Override
    public void sendPasswordResetEmail(String toEmail, String fullName, String resetLink) {
        log.info("[DEV MAIL] Đặt lại mật khẩu cho {} <{}>: {}", fullName, toEmail, resetLink);
    }
}
