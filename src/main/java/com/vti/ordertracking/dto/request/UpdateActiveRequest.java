package com.vti.ordertracking.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateActiveRequest(
        @NotNull(message = "Trạng thái không được để trống")
        Boolean active) {
}
