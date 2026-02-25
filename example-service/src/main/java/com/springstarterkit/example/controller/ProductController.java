package com.springstarterkit.example.controller;

import com.springstarterkit.common.audit.AuditAction;
import com.springstarterkit.common.audit.Auditable;
import com.springstarterkit.common.dto.ApiResponse;
import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;
import com.springstarterkit.example.dto.request.CreateProductRequest;
import com.springstarterkit.example.dto.request.UpdateProductRequest;
import com.springstarterkit.example.dto.response.ProductResponse;
import com.springstarterkit.example.service.ProductService;
import com.springstarterkit.security.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product management endpoints")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "List all products (paginated, public)")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getAllProducts(
            @Valid PaginationRequest paginationRequest) {
        // DEMONSTRATES: Pagination utility
        PagedResponse<ProductResponse> products = productService.getAllProducts(paginationRequest);
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID (public)")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable UUID id) {
        ProductResponse product = productService.getProductById(id);
        return ResponseEntity.ok(ApiResponse.success(product));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('WRITE_PRODUCTS')")
    @Auditable(action = AuditAction.CREATE, entity = "Product")
    @Operation(summary = "Create a new product (requires WRITE_PRODUCTS)")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody CreateProductRequest request) {
        // DEMONSTRATES: Getting current user from JWT
        String currentUser = SecurityUtils.getCurrentUsername();
        ProductResponse product = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created by " + currentUser, product));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('WRITE_PRODUCTS')")
    @Auditable(action = AuditAction.UPDATE, entity = "Product")
    @Operation(summary = "Update a product (requires WRITE_PRODUCTS)")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request) {
        ProductResponse product = productService.updateProduct(id, request);
        return ResponseEntity.ok(ApiResponse.success("Product updated", product));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('DELETE_PRODUCTS')")
    @Auditable(action = AuditAction.DELETE, entity = "Product")
    @Operation(summary = "Delete a product (requires ADMIN or DELETE_PRODUCTS)")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }

    @GetMapping("/my-products")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get products created by current user")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getMyProducts(
            @Valid PaginationRequest paginationRequest) {
        // DEMONSTRATES: Filtering by current user extracted from JWT
        String userId = SecurityUtils.getCurrentUserId();
        PagedResponse<ProductResponse> products = productService.getProductsByCreator(userId, paginationRequest);
        return ResponseEntity.ok(ApiResponse.success(products));
    }
}
