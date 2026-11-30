package com.vti.ordertracking.service;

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
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface UserService {

    public User createUser(String email, String rawPassword, String fullName, String phone, Role role);

    public UserResponse getById(String userId);

    public UserResponse updateProfile(String userId, UpdateProfileRequest request);

    // ------------------------------------------------------------------ ADMIN

    public PageResponse<UserResponse> search(Role role, Boolean active, String keyword,
                                             int page, int size, String sortBy, String direction);

    public UserResponse adminCreate(AdminCreateUserRequest request);

    public UserResponse updateStatus(String currentUserId, String targetUserId, boolean active);
}