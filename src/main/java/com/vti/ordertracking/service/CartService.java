package com.vti.ordertracking.service;

import com.vti.ordertracking.dto.request.AddCartItemRequest;
import com.vti.ordertracking.dto.request.UpdateCartItemRequest;
import com.vti.ordertracking.dto.response.CartResponse;

public interface CartService {
    CartResponse getCart(String s);

    CartResponse addItem(String s, AddCartItemRequest request);

    CartResponse updateItem(String s, String itemId, UpdateCartItemRequest request);

    CartResponse removeItem(String s, String itemId);

    CartResponse clear(String s);
}
