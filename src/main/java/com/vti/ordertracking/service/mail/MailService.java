package com.vti.ordertracking.service.mail;

public interface MailService {

    void sendPasswordResetEmail(String toEmail, String fullName, String resetLink);
}
