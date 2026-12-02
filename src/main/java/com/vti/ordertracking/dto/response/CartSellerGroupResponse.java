package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CartSellerGroupResponse(
        String sellerId,
        String shopName,
        List<CartItemResponse> items,
        BigDecimal subtotal) {
}
