package com.aarah.backend.favorite.service.impl;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.favorite.dto.FavoriteRequest;
import com.aarah.backend.favorite.dto.FavoriteResponse;
import com.aarah.backend.media.service.ProductMediaUrlService;
import com.aarah.backend.product.dto.ProductResponse;
import com.aarah.backend.product.mapper.ProductMapper;
import com.aarah.backend.favorite.entity.Favorite;
import com.aarah.backend.favorite.repository.FavoriteRepository;
import com.aarah.backend.product.entity.ProductImage;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.repository.ProductImageRepository;
import com.aarah.backend.favorite.service.FavoriteService;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * One row per user+product.
 */
@Service
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductMediaUrlService productMediaUrlService;

    public FavoriteServiceImpl(FavoriteRepository favoriteRepository,
                               UserRepository userRepository,
                               ProductRepository productRepository,
                               ProductImageRepository productImageRepository,
                               ProductMediaUrlService productMediaUrlService) {
        this.favoriteRepository = favoriteRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.productMediaUrlService = productMediaUrlService;
    }

    @Override
    @Transactional
    public FavoriteResponse add(Long authenticatedUserId, FavoriteRequest request) {
        User user = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (favoriteRepository.existsByUser_IdAndProduct_Id(user.getId(), product.getId())) {
            throw new BadRequestException("Already in favorites");
        }
        Favorite f = new Favorite();
        f.setUser(user);
        f.setProduct(product);
        return new FavoriteResponse(favoriteRepository.save(f).getId());
    }

    @Override
    @Transactional
    public void remove(Long userId, Long productId) {
        Favorite favorite = favoriteRepository
                .findByUser_IdAndProduct_Id(userId, productId)
                .orElse(null);

        if (favorite != null) {
            favoriteRepository.delete(favorite);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public java.util.List<ProductResponse> listByUser(Long userId) {
        List<Favorite> favorites = favoriteRepository.findByUser_IdOrderByIdDesc(userId);
        List<Long> productIds = favorites.stream()
                .map(f -> f.getProduct().getId())
                .distinct()
                .toList();

        Map<Long, ProductImage> primaryByProduct = productImageRepository
                .findByProductIdInAndIsPrimaryTrue(productIds)
                .stream()
                .collect(Collectors.toMap(
                        img -> img.getProduct().getId(),
                        img -> img,
                        (left, right) -> left
                ));

        Map<Long, ProductImage> firstByProduct = productImageRepository
                .findByProductIdIn(productIds)
                .stream()
                .collect(Collectors.groupingBy(img -> img.getProduct().getId()))
                .entrySet()
                .stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .sorted(Comparator
                                        .comparing(ProductImage::getDisplayOrder, Comparator.nullsLast(Integer::compareTo))
                                        .thenComparing(ProductImage::getId, Comparator.nullsLast(Long::compareTo)))
                                .findFirst()
                                .orElse(null)
                ));

        return favorites.stream()
                .map(f -> {
                    Long pid = f.getProduct().getId();
                    ProductImage selected = primaryByProduct.get(pid);
                    if (selected == null) {
                        selected = firstByProduct.get(pid);
                    }
                    String image = selected != null
                            ? productMediaUrlService.productImageUrl(selected.getId())
                            : null;

                    return ProductMapper.toResponse(f.getProduct(), image);
                })
                .toList();
    }
}
