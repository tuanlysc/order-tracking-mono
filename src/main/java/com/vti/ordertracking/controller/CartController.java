package com.vti.ordertracking.controller;

import com.vti.ordertracking.common.ApiResponse;
import com.vti.ordertracking.dto.request.AddCartItemRequest;
import com.vti.ordertracking.dto.request.UpdateCartItemRequest;
import com.vti.ordertracking.dto.response.CartResponse;
import com.vti.ordertracking.security.SecurityUtils;
import com.vti.ordertracking.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ApiResponse<CartResponse> getCart() {
        return ApiResponse.ok(cartService.getCart(SecurityUtils.requireCurrentUserId()));
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.ok("Đã thêm vào giỏ hàng", cartService.addItem(SecurityUtils.requireCurrentUserId(), request));
    }

    @PutMapping("/items/{itemId}")
    public ApiResponse<CartResponse> updateItem(@PathVariable String itemId,
                                                @Valid @RequestBody UpdateCartItemRequest request) {
        return ApiResponse.ok("Đã cập nhật giỏ hàng",
                cartService.updateItem(SecurityUtils.requireCurrentUserId(), itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeItem(@PathVariable String itemId) {
        return ApiResponse.ok("Đã xóa khỏi giỏ hàng", cartService.removeItem(SecurityUtils.requireCurrentUserId(), itemId));
    }

    @DeleteMapping
    public ApiResponse<CartResponse> clear() {
        return ApiResponse.ok("Đã làm trống giỏ hàng", cartService.clear(SecurityUtils.requireCurrentUserId()));
    }
}
