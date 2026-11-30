package com.vti.ordertracking.config;

import com.vti.ordertracking.common.ValidationRules;
import com.vti.ordertracking.enums.Role;
import com.vti.ordertracking.repository.UserRepository;
import com.vti.ordertracking.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final BootstrapAdminProperties properties;
    private final UserRepository userRepository;
    private final UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        if (isBlank(properties.email()) || isBlank(properties.password())) {
            log.info("Bỏ qua tạo admin đầu tiên (chưa cấu hình BOOTSTRAP_ADMIN_EMAIL / BOOTSTRAP_ADMIN_PASSWORD)");
            return;
        }
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!properties.password().matches(ValidationRules.PASSWORD_REGEX)) {
            log.warn("Không tạo admin đầu tiên: {}", ValidationRules.PASSWORD_MESSAGE);
            return;
        }
        userService.createUser(properties.email(), properties.password(), properties.fullName(), null, Role.ADMIN);
        log.info("Đã tạo tài khoản ADMIN đầu tiên: {}", properties.email());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
