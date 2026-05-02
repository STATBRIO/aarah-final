package com.aarah.backend.product.service.impl;

import com.aarah.backend.exception.DuplicateResourceException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.product.dto.ProductSizeRequest;
import com.aarah.backend.product.dto.ProductSizeResponse;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.mapper.ProductSizeMapper;
import static com.aarah.backend.product.mapper.ProductSizeMapper.normalizeColor;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.product.service.ProductSizeService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Implementation of ProductSizeService.
 *
 * Handles inventory management for product sizes.
 */
@Service
public class ProductSizeServiceImpl implements ProductSizeService {

    private final ProductSizeRepository productSizeRepository;
    private final ProductRepository productRepository;

    /**
     * Constructor injection.
     */
    public ProductSizeServiceImpl(ProductSizeRepository productSizeRepository,
                                  ProductRepository productRepository) {
        this.productSizeRepository = productSizeRepository;
        this.productRepository = productRepository;
    }

    /**
     * Adds a new size for a product.
     */
    @Override
    public ProductSizeResponse addProductSize(Long productId, ProductSizeRequest request) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        String colorKey = normalizeColor(request.getColor());
        if (productSizeRepository.existsByProductIdAndSizeAndColor(productId, request.getSize(), colorKey)) {
            throw new DuplicateResourceException("Variant already exists for this product");
        }

        ProductSize size = ProductSizeMapper.toEntity(request, product);

        ProductSize saved = productSizeRepository.save(size);

        return ProductSizeMapper.toResponse(saved);
    }

    /**
     * Retrieves all sizes for an ACTIVE product to USER.
     * This method is used by customer APIs.
     */
    @Override
    public List<ProductSizeResponse> getProductSizes(Long productId) {

        Product product = productRepository.findByIdAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        return productSizeRepository.findByProductIdAndIsActiveTrue(product.getId())
                .stream()
                .map(ProductSizeMapper::toResponse)
                .toList();
    }

    /**
     * Retrieves all sizes to ADMIN ,
     * even though it is INACTIVE
     * This method is used by customer APIs.
     */
    @Override
    public List<ProductSizeResponse> getProductSizesForAdmin(Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        return productSizeRepository.findByProductId(product.getId())
                .stream()
                .map(ProductSizeMapper::toResponse)
                .toList();
    }

    /**
     * Retrieves a single product size by ID.
     *
     * <p>
     * Used by cart and order modules to identify
     * the exact product variant selected by the user.
     *
     * @param sizeId product size ID
     * @return product size response
     */
    @Override
    public ProductSizeResponse getProductSizeById(Long sizeId) {

        ProductSize size = productSizeRepository.findById(sizeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product size not found"));

        return ProductSizeMapper.toResponse(size);
    }

    /**
     * Retrieves an ACTIVE product size for cart validation.
     */
    @Override
    public ProductSizeResponse getActiveProductSize(Long sizeId) {

        ProductSize size = productSizeRepository.findById(sizeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product size not found"));

        if (!size.getIsActive()) {
            throw new RuntimeException("Product size is inactive");
        }

        if (!size.getProduct().getIsActive()) {
            throw new RuntimeException("Product is inactive");
        }

        if (size.getStock() <= 0) {
            throw new RuntimeException("Product is out of stock");
        }

        return ProductSizeMapper.toResponse(size);
    }

    /**
     * Updates stock or size label.
     */
    @Override
    public ProductSizeResponse updateProductSize(Long id, ProductSizeRequest request) {

        ProductSize size = productSizeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product size not found"));

        size.setSize(request.getSize());
        size.setStock(request.getStock());
        size.setColor(normalizeColor(request.getColor()));
        size.setVariantPrice(request.getVariantPrice());

        ProductSize updated = productSizeRepository.save(size);

        return ProductSizeMapper.toResponse(updated);
    }

    /**
     * Soft deletes a product size.
     */
    @Override
    public void deleteProductSize(Long id) {

        ProductSize size = productSizeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product size not found"));

        size.setIsActive(false);

        productSizeRepository.save(size);
    }
}