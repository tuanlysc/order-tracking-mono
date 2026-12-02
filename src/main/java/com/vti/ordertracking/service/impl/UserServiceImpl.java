package com.vti.ordertracking.service.impl;

import com.vti.ordertracking.common.PageResponse;
import com.vti.ordertracking.dto.request.AdminCreateUserRequest;
import com.vti.ordertracking.dto.request.UpdateProfileRequest;
import com.vti.ordertracking.dto.response.UserResponse;
import com.vti.ordertracking.entity.User;
import com.vti.ordertracking.enums.Role;
import com.vti.ordertracking.exception.BusinessException;
import com.vti.ordertracking.exception.ErrorCode;
import com.vti.ordertracking.mapper.UserMapper;
import com.vti.ordertracking.repository.RefreshTokenRepository;
import com.vti.ordertracking.repository.UserRepository;
import com.vti.ordertracking.service.UserService;
import jakarta.persistence.criteria.Predicate;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE,  makeFinal = true)
public class UserServiceImpl implements UserService {

    @NonFinal
    protected Set<String> SORTABLE_FIELDS = Set.of("createdAt", "email", "fullName", "role");
    @NonFinal
    protected int MAX_PAGE_SIZE = 100;
    @NonFinal
    protected char LIKE_ESCAPE = '!';

    UserRepository userRepository;
    RefreshTokenRepository refreshTokenRepository;
    PasswordEncoder passwordEncoder;
    UserMapper userMapper;

    @Override
    @Transactional
    public User createUser(String email, String rawPassword, String fullName, String phone, Role role) {
        String normalizedEmail = normalizeEmail(email);
        String normalizedPhone = blankToNull(phone);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BusinessException(ErrorCode.USER_EMAIL_EXISTED);
        }
        if (normalizedPhone != null && userRepository.existsByPhone(normalizedPhone)) {
            throw new BusinessException(ErrorCode.USER_PHONE_EXISTED);
        }

        User user = User.builder()
                .email(normalizedEmail)
                .phone(normalizedPhone)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(fullName.trim())
                .role(role)
                .build();
        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(String userId) {
        return userMapper.toResponse(findOrThrow(userId));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(String userId, UpdateProfileRequest request) {
        User user = findOrThrow(userId);
        String phone = blankToNull(request.phone());
        if (phone != null && userRepository.existsByPhoneAndIdNot(phone, userId)) {
            throw new BusinessException(ErrorCode.USER_PHONE_EXISTED);
        }
        user.setFullName(request.fullName().trim());
        user.setPhone(phone);
        user.setAvatarUrl(blankToNull(request.avatarUrl()));
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(Role role, Boolean active, String keyword, int page, int size, String sortBy, String direction) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER,
                    "page phải từ 0 trở lên và size phải từ 1 đến " + MAX_PAGE_SIZE);
        }
        if (!SORTABLE_FIELDS.contains(sortBy)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER,
                    "sortBy chỉ nhận một trong các giá trị: " + String.join(", ", SORTABLE_FIELDS));
        }
        Sort.Direction sortDirection = Sort.Direction.fromOptionalString(direction)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER,
                        "direction chỉ nhận asc hoặc desc"));

        // Thêm id làm khóa sắp xếp phụ để thứ tự phân trang ổn định khi giá trị sắp xếp trùng nhau
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy).and(Sort.by("id")));
        Page<User> result = userRepository.findAll(buildSearchSpec(role, active, keyword), pageable);
        return PageResponse.from(result.map(userMapper::toResponse));
    }

    @Override
    @Transactional
    public UserResponse adminCreate(AdminCreateUserRequest request) {
        User user = createUser(request.email(), request.password(), request.fullName(),
                request.phone(), request.role());
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateStatus(String currentUserId, String targetUserId, boolean active) {
        if (!active && targetUserId.equals(currentUserId)) {
            throw new BusinessException(ErrorCode.USER_CANNOT_LOCK_SELF);
        }
        User user = findOrThrow(targetUserId);
        user.setActive(active);
        if (!active) {
            refreshTokenRepository.revokeAllByUserId(user.getId(), LocalDateTime.now());
        }
        return userMapper.toResponse(user);
    }

    private User findOrThrow(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private Specification<User> buildSearchSpec(Role role, Boolean active, String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + escapeLike(keyword.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("email")), pattern, LIKE_ESCAPE),
                        cb.like(cb.lower(root.<String>get("fullName")), pattern, LIKE_ESCAPE),
                        cb.like(root.<String>get("phone"), pattern, LIKE_ESCAPE)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
