package com.vti.ordertracking.service;

import com.vti.ordertracking.dto.request.CategoryRequest;
import com.vti.ordertracking.dto.response.CategoryResponse;
import com.vti.ordertracking.entity.Category;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Set;

public interface CategoryService {
    List<CategoryResponse> getTree();

    CategoryResponse create(CategoryRequest request);

    CategoryResponse update(String id,CategoryRequest request);
}
