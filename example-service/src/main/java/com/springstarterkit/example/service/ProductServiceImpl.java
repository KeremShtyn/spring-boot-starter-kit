package com.springstarterkit.example.service;

import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;
import com.springstarterkit.common.exception.ConflictException;
import com.springstarterkit.common.exception.ResourceNotFoundException;
import com.springstarterkit.example.dto.request.CreateProductRequest;
import com.springstarterkit.example.dto.request.UpdateProductRequest;
import com.springstarterkit.example.dto.response.ProductResponse;
import com.springstarterkit.example.entity.Category;
import com.springstarterkit.example.entity.Product;
import com.springstarterkit.example.mapper.ProductMapper;
import com.springstarterkit.example.repository.CategoryRepository;
import com.springstarterkit.example.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    @Override
    public PagedResponse<ProductResponse> getAllProducts(PaginationRequest paginationRequest) {
        Page<Product> products = productRepository.findByActiveTrue(paginationRequest.toPageable());
        return PagedResponse.from(products.map(productMapper::toProductResponse));
    }

    @Override
    public ProductResponse getProductById(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return productMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (request.getSku() != null && productRepository.existsBySku(request.getSku())) {
            throw new ConflictException("Product with SKU '" + request.getSku() + "' already exists");
        }

        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        String slug = generateSlug(request.getName());

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .slug(slug)
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .sku(request.getSku())
                .category(category)
                .build();

        product = productRepository.save(product);
        return productMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(UUID id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        if (request.getName() != null) {
            product.setName(request.getName());
            product.setSlug(generateSlug(request.getName()));
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
        }
        if (request.getStockQuantity() != null) {
            product.setStockQuantity(request.getStockQuantity());
        }
        if (request.getSku() != null) {
            product.setSku(request.getSku());
        }
        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }
        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
            product.setCategory(category);
        }

        product = productRepository.save(product);
        return productMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public void deleteProduct(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        productRepository.delete(product);
    }

    @Override
    public PagedResponse<ProductResponse> getProductsByCreator(String userId, PaginationRequest paginationRequest) {
        Page<Product> products = productRepository.findByCreatedBy(userId, paginationRequest.toPageable());
        return PagedResponse.from(products.map(productMapper::toProductResponse));
    }

    private String generateSlug(String name) {
        return name.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "")
                + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
