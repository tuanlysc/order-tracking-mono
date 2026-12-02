package com.vti.ordertracking.service;

import com.vti.ordertracking.common.PageResponse;
import com.vti.ordertracking.dto.request.AdminCreateUserRequest;
import com.vti.ordertracking.dto.request.UpdateProfileRequest;
import com.vti.ordertracking.dto.response.UserResponse;
import com.vti.ordertracking.entity.User;
import com.vti.ordertracking.enums.Role;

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