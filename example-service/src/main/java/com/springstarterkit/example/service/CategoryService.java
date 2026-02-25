package com.springstarterkit.example.service;

import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;
import com.springstarterkit.example.dto.request.CreateCategoryRequest;
import com.springstarterkit.example.dto.response.CategoryResponse;

import java.util.UUID;

public interface CategoryService {

    PagedResponse<CategoryResponse> getAllCategories(PaginationRequest paginationRequest);

    CategoryResponse getCategoryById(UUID id);

    CategoryResponse createCategory(CreateCategoryRequest request);

    CategoryResponse updateCategory(UUID id, CreateCategoryRequest request);

    void deleteCategory(UUID id);
}
