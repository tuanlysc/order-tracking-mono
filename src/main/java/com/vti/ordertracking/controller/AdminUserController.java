package com.vti.ordertracking.controller;

import com.vti.ordertracking.common.ApiResponse;
import com.vti.ordertracking.common.PageResponse;
import com.vti.ordertracking.dto.request.AdminCreateUserRequest;
import com.vti.ordertracking.dto.request.UpdateUserStatusRequest;
import com.vti.ordertracking.dto.response.UserResponse;
import com.vti.ordertracking.enums.Role;
import com.vti.ordertracking.security.SecurityUtils;
import com.vti.ordertracking.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> search(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        return ApiResponse.ok(userService.search(role, active, keyword, page, size, sortBy, direction));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getById(@PathVariable String id) {
        return ApiResponse.ok(userService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> create(@Valid @RequestBody AdminCreateUserRequest request) {
        return ApiResponse.ok("Tạo tài khoản thành công", userService.adminCreate(request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<UserResponse> updateStatus(@PathVariable String id,
                                                  @Valid @RequestBody UpdateUserStatusRequest request) {
        UserResponse response = userService.updateStatus(
                SecurityUtils.requireCurrentUserId(), id, request.active());
        return ApiResponse.ok(request.active() ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản", response);
    }
}
