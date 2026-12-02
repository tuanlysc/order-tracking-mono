package com.vti.ordertracking.service.impl;

import com.vti.ordertracking.dto.request.AddCartItemRequest;
import com.vti.ordertracking.dto.request.UpdateCartItemRequest;
import com.vti.ordertracking.dto.response.CartResponse;
import com.vti.ordertracking.service.CartService;
import org.springframework.stereotype.Service;

@Service
public class CartServiceImpl implements CartService {
    @Override
    public CartResponse getCart(String s) {
        return null;
    }

    @Override
    public CartResponse addItem(String s, AddCartItemRequest request) {
        return null;
    }

    @Override
    public CartResponse updateItem(String s, String itemId, UpdateCartItemRequest request) {
        return null;
    }

    @Override
    public CartResponse removeItem(String s, String itemId) {
        return null;
    }

    @Override
    public CartResponse clear(String s) {
        return null;
    }
}
