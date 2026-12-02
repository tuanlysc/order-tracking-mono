package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        List<CartSellerGroupResponse> sellers,
        int totalItems,
        int totalQuantity,
        BigDecimal subtotal,
        boolean hasIssues) {
}
