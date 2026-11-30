package com.vti.ordertracking.controller;

import com.vti.ordertracking.common.ApiResponse;
import com.vti.ordertracking.dto.response.CategoryResponse;
import com.vti.ordertracking.service.CategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<CategoryResponse>> tree() {
        return ApiResponse.ok(categoryService.getTree());
    }
}
