package com.vti.ordertracking.service;

import com.vti.ordertracking.config.JwtProperties;
import com.vti.ordertracking.config.PasswordResetProperties;
import com.vti.ordertracking.dto.request.ChangePasswordRequest;
import com.vti.ordertracking.dto.request.ForgotPasswordRequest;
import com.vti.ordertracking.dto.request.LoginRequest;
import com.vti.ordertracking.dto.request.RefreshTokenRequest;
import com.vti.ordertracking.dto.request.RegisterRequest;
import com.vti.ordertracking.dto.request.ResetPasswordRequest;
import com.vti.ordertracking.dto.response.TokenResponse;
import com.vti.ordertracking.dto.response.UserResponse;
import com.vti.ordertracking.entity.PasswordResetToken;
import com.vti.ordertracking.entity.RefreshToken;
import com.vti.ordertracking.entity.User;
import com.vti.ordertracking.enums.Role;
import com.vti.ordertracking.enums.TokenPurpose;
import com.vti.ordertracking.exception.BusinessException;
import com.vti.ordertracking.exception.ErrorCode;
import com.vti.ordertracking.mapper.UserMapper;
import com.vti.ordertracking.repository.PasswordResetTokenRepository;
import com.vti.ordertracking.repository.RefreshTokenRepository;
import com.vti.ordertracking.repository.UserRepository;
import com.vti.ordertracking.security.JwtService;
import com.vti.ordertracking.security.TokenUtils;
import com.vti.ordertracking.service.mail.MailService;
import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    /** Các role được phép tự đăng ký. SHIPPER, WAREHOUSE, ADMIN phải do ADMIN tạo. */
    private static final Set<Role> SELF_REGISTER_ROLES = EnumSet.of(Role.CUSTOMER, Role.SELLER);

    private final UserService userService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordResetProperties passwordResetProperties;
    private final MailService mailService;
    private final UserMapper userMapper;

    private String dummyPasswordHash;

    @PostConstruct
    void initDummyPasswordHash() {
        this.dummyPasswordHash = passwordEncoder.encode("not-a-real-password-1");
    }

    // ------------------------------------------------------------------ Đăng ký / đăng nhập

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (!SELF_REGISTER_ROLES.contains(request.role())) {
            throw new BusinessException(ErrorCode.AUTH_ROLE_NOT_ALLOWED);
        }
        User user = userService.createUser(request.email(), request.password(), request.fullName(),
                request.phone(), request.role());
        return userMapper.toResponse(user);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(normalizeEmail(request.email()));
        if (found.isEmpty()) {
            passwordEncoder.matches(request.password(), dummyPasswordHash);
            throw new BusinessException(ErrorCode.AUTH_INVALID_CREDENTIALS);
        }
        User user = found.get();
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_INVALID_CREDENTIALS);
        }
        // Kiểm tra khóa SAU khi đúng mật khẩu: chỉ chủ tài khoản thật mới biết tài khoản đang bị khóa
        if (!user.isActive()) {
            throw new BusinessException(ErrorCode.AUTH_ACCOUNT_LOCKED);
        }
        user.setLastLoginAt(LocalDateTime.now());
        return issueTokens(user);
    }

    // ------------------------------------------------------------------ Refresh / đăng xuất

    @Transactional(noRollbackFor = BusinessException.class)
    public TokenResponse refresh(RefreshTokenRequest request) {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken token = refreshTokenRepository
                .findByTokenHashForUpdate(TokenUtils.sha256Hex(request.refreshToken()))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_INVALID_REFRESH_TOKEN));
        User user = token.getUser();

        if (token.isRevoked()) {
            log.warn("Refresh token đã thu hồi bị dùng lại, thu hồi toàn bộ phiên của user {}", user.getId());
            refreshTokenRepository.revokeAllByUserId(user.getId(), now);
            throw new BusinessException(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);
        }
        if (token.isExpired(now)) {
            throw new BusinessException(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);
        }
        if (!user.isActive()) {
            refreshTokenRepository.revokeAllByUserId(user.getId(), now);
            throw new BusinessException(ErrorCode.AUTH_ACCOUNT_LOCKED);
        }

        token.setRevokedAt(now);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String currentUserId, String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(TokenUtils.sha256Hex(rawRefreshToken)).ifPresent(token -> {
            if (token.getUser().getId().equals(currentUserId) && !token.isRevoked()) {
                token.setRevokedAt(LocalDateTime.now());
            }
        });
    }

    // ------------------------------------------------------------------ Quên / đặt lại / đổi mật khẩu

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(User::isActive)
                .ifPresent(user -> {
                    LocalDateTime now = LocalDateTime.now();
                    // Mỗi lúc chỉ có 1 liên kết còn hiệu lực
                    passwordResetTokenRepository.invalidateAllUnused(user.getId(), TokenPurpose.RESET_PASSWORD, now);

                    String rawToken = TokenUtils.generateToken();
                    passwordResetTokenRepository.save(PasswordResetToken.builder()
                            .user(user)
                            .tokenHash(TokenUtils.sha256Hex(rawToken))
                            .purpose(TokenPurpose.RESET_PASSWORD)
                            .expiresAt(now.plus(passwordResetProperties.tokenTtl()))
                            .build());

                    mailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), buildResetLink(rawToken));
                });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        LocalDateTime now = LocalDateTime.now();
        PasswordResetToken token = passwordResetTokenRepository
                .findByTokenHashAndPurposeForUpdate(TokenUtils.sha256Hex(request.token()), TokenPurpose.RESET_PASSWORD)
                .filter(t -> t.isUsable(now))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_INVALID_RESET_TOKEN));

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        token.setUsedAt(now);
        // Đặt lại mật khẩu thì mọi thiết bị phải đăng nhập lại
        refreshTokenRepository.revokeAllByUserId(user.getId(), now);
    }

    @Transactional
    public void changePassword(String userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_WRONG_CURRENT_PASSWORD);
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_SAME_PASSWORD);
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        // Đổi mật khẩu thì thu hồi mọi phiên. Access token hiện tại vẫn dùng được tới khi hết hạn (tối đa 15 phút)
        refreshTokenRepository.revokeAllByUserId(userId, LocalDateTime.now());
    }

    // ------------------------------------------------------------------ Nội bộ

    private TokenResponse issueTokens(User user) {
        JwtService.AccessToken accessToken = jwtService.generateAccessToken(user);

        String rawRefreshToken = TokenUtils.generateToken();
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(TokenUtils.sha256Hex(rawRefreshToken))
                .expiresAt(LocalDateTime.now().plus(jwtProperties.refreshTokenTtl()))
                .build());

        return new TokenResponse(
                accessToken.value(),
                TOKEN_TYPE,
                accessToken.expiresInSeconds(),
                rawRefreshToken,
                jwtProperties.refreshTokenTtl().toSeconds(),
                userMapper.toResponse(user));
    }

    private String buildResetLink(String rawToken) {
        return UriComponentsBuilder.fromUriString(passwordResetProperties.frontendUrl())
                .queryParam("token", rawToken)
                .build()
                .toUriString();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
