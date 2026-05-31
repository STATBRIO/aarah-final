package com.aarah.backend.product.service.impl;

import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.product.dto.ProductImageRequest;
import com.aarah.backend.product.dto.ProductImageResponse;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductImage;
import com.aarah.backend.product.mapper.ProductImageMapper;
import com.aarah.backend.product.repository.ProductImageRepository;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.product.service.ProductImageService;
import com.aarah.backend.upload.service.StorageService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Implementation of ProductImageService.
 *
 * <p>
 * Handles business logic for managing product images.
 */
@Service
public class ProductImageServiceImpl implements ProductImageService {

    private final ProductImageRepository productImageRepository;
    private final ProductRepository productRepository;
    private final StorageService storageService;

    /**
     * Constructor injection.
     *
     * @param productImageRepository repository for product images
     * @param productRepository repository for products
     * @param storageService object storage for managed media cleanup
     */
    public ProductImageServiceImpl(ProductImageRepository productImageRepository,
                                   ProductRepository productRepository,
                                   StorageService storageService) {
        this.productImageRepository = productImageRepository;
        this.productRepository = productRepository;
        this.storageService = storageService;
    }

    /**
     * Adds a new image to a product.
     */
    @Override
    public ProductImageResponse addProductImage(Long productId, ProductImageRequest request) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        ProductImage image = ProductImageMapper.toEntity(request, product);

        /*
         * Check if a primary image already exists for this product.
         */
        boolean hasPrimaryImage =
                productImageRepository.existsByProductIdAndIsPrimaryTrue(productId);

        /*
         * If no primary image exists, mark this one as primary.
         */
        image.setIsPrimary(!hasPrimaryImage);

        ProductImage saved = productImageRepository.save(image);

        return ProductImageMapper.toResponse(saved);
    }

    /**
     * Retrieves all images for a product.
     */
    @Override
    public List<ProductImageResponse> getProductImages(Long productId) {

        return productImageRepository.findByProductId(productId)
                .stream()
                .map(ProductImageMapper::toResponse)
                .toList();
    }

    /**
     * Deletes a product image.
     */
    @Override
    public void deleteProductImage(Long imageId) {

        ProductImage image = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Product image not found"));

        String imageUrl = image.getImageUrl();
        productImageRepository.delete(image);
        storageService.deleteIfManaged(imageUrl);
    }
}