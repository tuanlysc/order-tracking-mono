package com.vti.ordertracking.dto.response;

import java.util.List;

public record CategoryResponse(String id, String name, String parentId, List<CategoryResponse> children) {
}
