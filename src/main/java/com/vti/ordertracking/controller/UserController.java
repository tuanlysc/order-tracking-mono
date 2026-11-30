package com.vti.ordertracking.controller;

import com.vti.ordertracking.common.ApiResponse;
import com.vti.ordertracking.dto.request.UpdateProfileRequest;
import com.vti.ordertracking.dto.response.UserResponse;
import com.vti.ordertracking.security.SecurityUtils;
import com.vti.ordertracking.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<UserResponse> getMe() {
        return ApiResponse.ok(userService.getById(SecurityUtils.requireCurrentUserId()));
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("Cập nhật hồ sơ thành công",
                userService.updateProfile(SecurityUtils.requireCurrentUserId(), request));
    }
}
