package com.springstarterkit.example.service;

import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;
import com.springstarterkit.example.dto.request.CreateProductRequest;
import com.springstarterkit.example.dto.request.UpdateProductRequest;
import com.springstarterkit.example.dto.response.ProductResponse;

import java.util.UUID;

public interface ProductService {

    PagedResponse<ProductResponse> getAllProducts(PaginationRequest paginationRequest);

    ProductResponse getProductById(UUID id);

    ProductResponse createProduct(CreateProductRequest request);

    ProductResponse updateProduct(UUID id, UpdateProductRequest request);

    void deleteProduct(UUID id);

    PagedResponse<ProductResponse> getProductsByCreator(String userId, PaginationRequest paginationRequest);
}
