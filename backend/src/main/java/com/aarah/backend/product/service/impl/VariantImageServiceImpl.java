package com.aarah.backend.product.service.impl;

import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.product.dto.VariantImageRequest;
import com.aarah.backend.product.dto.VariantImageResponse;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.entity.VariantImage;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.product.repository.VariantImageRepository;
import com.aarah.backend.product.service.VariantImageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Variant image management.
 */
@Service
public class VariantImageServiceImpl implements VariantImageService {

    private final VariantImageRepository variantImageRepository;
    private final ProductSizeRepository productSizeRepository;

    public VariantImageServiceImpl(VariantImageRepository variantImageRepository,
                                   ProductSizeRepository productSizeRepository) {
        this.variantImageRepository = variantImageRepository;
        this.productSizeRepository = productSizeRepository;
    }

    @Override
    @Transactional
    public VariantImageResponse addVariantImage(Long variantId, VariantImageRequest request) {
        ProductSize variant = productSizeRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product size not found"));

        VariantImage image = new VariantImage();
        image.setVariant(variant);
        image.setImageUrl(request.getImageUrl());
        image.setDisplayOrder(request.getDisplayOrder() == null ? 0 : request.getDisplayOrder());

        List<VariantImage> existing = variantImageRepository.findByVariantIdOrderByDisplayOrderAscIdAsc(variantId);
        boolean requestedPrimary = Boolean.TRUE.equals(request.getIsPrimary());
        if (requestedPrimary) {
            for (VariantImage row : existing) {
                if (Boolean.TRUE.equals(row.getIsPrimary())) {
                    row.setIsPrimary(false);
                }
            }
        }

        boolean hasPrimary = existing.stream().anyMatch(i -> Boolean.TRUE.equals(i.getIsPrimary()));
        image.setIsPrimary(requestedPrimary || !hasPrimary);

        variantImageRepository.saveAll(existing);
        VariantImage saved = variantImageRepository.save(image);
        return toResponse(saved);
    }

    @Override
    public List<VariantImageResponse> getVariantImages(Long variantId) {
        if (!productSizeRepository.existsById(variantId)) {
            throw new ResourceNotFoundException("Product size not found");
        }
        return variantImageRepository.findByVariantIdOrderByDisplayOrderAscIdAsc(variantId)
                .stream()
                .sorted(Comparator.comparing(VariantImage::getDisplayOrder)
                        .thenComparing(VariantImage::getId))
                .map(this::toResponse)
                .toList();
    }

    private VariantImageResponse toResponse(VariantImage image) {
        return new VariantImageResponse(
                image.getId(),
                image.getImageUrl(),
                image.getIsPrimary(),
                image.getDisplayOrder()
        );
    }
}
