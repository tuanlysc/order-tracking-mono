package com.vti.ordertracking.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.password-reset")
public record PasswordResetProperties(
        @DefaultValue("30m") Duration tokenTtl,
        @DefaultValue("http://localhost:3000/reset-password") String frontendUrl) {
}
