package com.aarah.backend.product.service.impl;

import com.aarah.backend.category.entity.Category;
import com.aarah.backend.category.repository.CategoryRepository;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.DuplicateResourceException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.product.dto.AdminProductCreateRequest;
import com.aarah.backend.product.dto.AdminProductResponse;
import com.aarah.backend.product.dto.ProductImageResponse;
import com.aarah.backend.product.dto.ProductPatchRequest;
import com.aarah.backend.product.dto.ProductRequest;
import com.aarah.backend.product.dto.ProductResponse;
import com.aarah.backend.product.dto.StorefrontProductDetailResponse;
import com.aarah.backend.product.dto.VariantImageResponse;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductImage;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.entity.VariantImage;
import com.aarah.backend.product.enums.Size;
import com.aarah.backend.product.mapper.ProductMapper;
import com.aarah.backend.product.mapper.ProductSizeMapper;
import com.aarah.backend.product.repository.ProductImageRepository;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.product.repository.ProductSpecification;
import com.aarah.backend.product.repository.VariantImageRepository;
import com.aarah.backend.media.service.AdminMediaUrlService;
import com.aarah.backend.media.service.ProductMediaUrlService;
import com.aarah.backend.product.service.ProductService;
import com.aarah.backend.upload.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of ProductService.
 */
@Service
public class ProductServiceImpl implements ProductService {
    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductSizeRepository productSizeRepository;
    private final VariantImageRepository variantImageRepository;
    private final CartItemRepository cartItemRepository;
    private final PlatformTransactionManager transactionManager;
    private final StorageService storageService;
    private final ProductMediaUrlService productMediaUrlService;
    private final AdminMediaUrlService adminMediaUrlService;

    public ProductServiceImpl(ProductRepository productRepository,
                              CategoryRepository categoryRepository,
                              ProductImageRepository productImageRepository,
                              ProductSizeRepository productSizeRepository,
                              VariantImageRepository variantImageRepository,
                              CartItemRepository cartItemRepository,
                              PlatformTransactionManager transactionManager,
                              StorageService storageService,
                              ProductMediaUrlService productMediaUrlService,
                              AdminMediaUrlService adminMediaUrlService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productImageRepository = productImageRepository;
        this.productSizeRepository = productSizeRepository;
        this.variantImageRepository = variantImageRepository;
        this.cartItemRepository = cartItemRepository;
        this.transactionManager = transactionManager;
        this.storageService = storageService;
        this.productMediaUrlService = productMediaUrlService;
        this.adminMediaUrlService = adminMediaUrlService;
    }

    @Override
    public ProductResponse createProduct(ProductRequest request) {

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));

        Product product = ProductMapper.toEntity(request, category);

        if (productRepository.existsBySlug(product.getSlug())) {
            throw new DuplicateResourceException("Product with same slug already exists");
        }

        Product saved = productRepository.save(product);

        return ProductMapper.toResponse(saved, null);
    }

    @Override
    @Transactional
    public ProductResponse createFullProduct(AdminProductCreateRequest request) {
        log.info("Creating product: {}", request);
        String name = trimToNull(request.getName());
        if (name == null) {
            throw new BadRequestException("Product name is required");
        }

        Long categoryId = parseCategoryId(request.getCategoryId());
        if (categoryId == null) {
            throw new BadRequestException("Category is required");
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        String desiredSlug = trimToNull(request.getSeo() != null ? request.getSeo().getSlug() : null);
        String slug = generateSlug(desiredSlug != null ? desiredSlug : name);
        if (productRepository.existsBySlug(slug)) {
            throw new DuplicateResourceException("Product with same slug already exists");
        }

        Product product = new Product();
        product.setName(name);
        product.setSlug(slug);
        product.setCategory(category);
        product.setDescription(trimToNull(request.getDescription()));
        product.setShortDescription(trimToNull(request.getShortDescription()));
        product.setSku(trimToNull(request.getSku()));
        product.setBarcode(trimToNull(request.getBarcode()));
        product.setPrice(request.getPrice());
        product.setMrp(request.getMrp());
        product.setCostPrice(request.getCostPrice());
        product.setGstPercent(request.getGstPercent());
        product.setHsnCode(trimToNull(request.getHsnCode()));
        product.setFabric(trimToNull(request.getFabric()));
        product.setStatus(defaultString(trimToNull(request.getStatus()), "Draft"));
        product.setFeatured(Boolean.TRUE.equals(request.getFeatured()));
        product.setBestSeller(Boolean.TRUE.equals(request.getBestSeller()));
        product.setNewArrival(Boolean.TRUE.equals(request.getNewArrival()));
        product.setIsActive("Active".equalsIgnoreCase(product.getStatus()));
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            product.setTags(String.join(",", request.getTags().stream()
                    .map(this::trimToNull)
                    .filter(v -> v != null && !v.isBlank())
                    .toList()));
        }
        if (request.getSeo() != null) {
            product.setSeoTitle(trimToNull(request.getSeo().getTitle()));
            product.setSeoDescription(trimToNull(request.getSeo().getDescription()));
            product.setSeoKeywords(trimToNull(request.getSeo().getKeywords()));
            product.setSeoSlug(trimToNull(request.getSeo().getSlug()));
        }

        Product saved = productRepository.save(product);

        BigDecimal defaultVariantPrice = request.getPrice();
        List<ProductSize> variantRows = new ArrayList<>();
        log.info("Saving variants...");
        if (request.getVariants() != null) {
            for (AdminProductCreateRequest.VariantRequest v : request.getVariants()) {
                if (v == null) continue;
                Size size = parseSize(v.getSize());
                String color = ProductSizeMapper.normalizeColor(v.getColor());
                if (productSizeRepository.existsByProductIdAndSizeAndColor(saved.getId(), size, color)) {
                    throw new DuplicateResourceException("Variant already exists for this product");
                }

                BigDecimal variantPrice = v.getVariantPrice() != null ? v.getVariantPrice() : defaultVariantPrice;
                if (variantPrice == null || variantPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Variant price is required and must be greater than zero");
                }

                Integer stock = v.getStock() == null ? 0 : v.getStock();
                if (stock < 0) {
                    throw new BadRequestException("Stock cannot be negative");
                }

                ProductSize sizeRow = new ProductSize();
                sizeRow.setProduct(saved);
                sizeRow.setSize(size);
                sizeRow.setColor(color);
                sizeRow.setColorHex(trimToNull(v.getColorHex()));
                sizeRow.setSku(trimToNull(v.getSku()));
                sizeRow.setVariantPrice(variantPrice);
                sizeRow.setStock(stock);
                sizeRow.setIsActive(true);
                variantRows.add(sizeRow);
            }
        }
        if (!variantRows.isEmpty()) {
            productSizeRepository.saveAll(variantRows);
        }
        int totalStock = variantRows.stream().mapToInt(v -> v.getStock() == null ? 0 : v.getStock()).sum();
        log.info("Total stock calculated: {}", totalStock);

        List<ProductImage> imageRows = new ArrayList<>();
        log.info("Saving images...");
        if (request.getImages() != null) {
            for (int i = 0; i < request.getImages().size(); i++) {
                AdminProductCreateRequest.ImageRequest img = request.getImages().get(i);
                if (img == null) continue;
                String url = trimToNull(img.getUrl());
                if (url == null) {
                    url = trimToNull(img.getImageUrl());
                }
                if (url == null) continue;

                ProductImage row = new ProductImage();
                row.setProduct(saved);
                row.setImageUrl(url);
                row.setDisplayOrder(img.getOrder() != null ? img.getOrder() : (img.getPosition() != null ? img.getPosition() : i));
                row.setIsPrimary(Boolean.TRUE.equals(img.getIsPrimary()) || i == 0);
                imageRows.add(row);
            }
        }
        if (!imageRows.isEmpty()) {
            try {
                TransactionTemplate tx = new TransactionTemplate(transactionManager);
                tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                List<ProductImage> rowsToSave = List.copyOf(imageRows);
                tx.executeWithoutResult(status -> productImageRepository.saveAllAndFlush(rowsToSave));
            } catch (Exception e) {
                log.error("Image upload failed", e);
                imageRows.clear();
            }
        }

        return toProductResponse(saved, variantRows, imageRows);
    }

    @Override
    @Transactional
    public ProductResponse updateFullProduct(AdminProductCreateRequest request) {
        Long id = request.getId();
        if (id == null) {
            throw new BadRequestException("Product id is required");
        }
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        String name = trimToNull(request.getName());
        if (name == null) {
            throw new BadRequestException("Product name is required");
        }
        Long categoryId = parseCategoryId(request.getCategoryId());
        if (categoryId == null) {
            throw new BadRequestException("Category is required");
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        String desiredSlug = trimToNull(request.getSeo() != null ? request.getSeo().getSlug() : null);
        String slug = generateSlug(desiredSlug != null ? desiredSlug : name);
        if (!slug.equals(product.getSlug()) && productRepository.existsBySlug(slug)) {
            throw new DuplicateResourceException("Product with same slug already exists");
        }

        product.setName(name);
        product.setSlug(slug);
        product.setCategory(category);
        product.setDescription(trimToNull(request.getDescription()));
        product.setShortDescription(trimToNull(request.getShortDescription()));
        product.setSku(trimToNull(request.getSku()));
        product.setBarcode(trimToNull(request.getBarcode()));
        product.setPrice(request.getPrice());
        product.setMrp(request.getMrp());
        product.setCostPrice(request.getCostPrice());
        product.setGstPercent(request.getGstPercent());
        product.setHsnCode(trimToNull(request.getHsnCode()));
        product.setFabric(trimToNull(request.getFabric()));
        product.setStatus(defaultString(trimToNull(request.getStatus()), "Draft"));
        product.setFeatured(Boolean.TRUE.equals(request.getFeatured()));
        if (request.getBestSeller() != null) {
            product.setBestSeller(request.getBestSeller());
        }
        if (request.getNewArrival() != null) {
            product.setNewArrival(request.getNewArrival());
        }
        product.setIsActive("Active".equalsIgnoreCase(product.getStatus()));
        product.setTags(request.getTags() == null ? null : String.join(",", request.getTags()));
        if (request.getSeo() != null) {
            product.setSeoTitle(trimToNull(request.getSeo().getTitle()));
            product.setSeoDescription(trimToNull(request.getSeo().getDescription()));
            product.setSeoKeywords(trimToNull(request.getSeo().getKeywords()));
            product.setSeoSlug(trimToNull(request.getSeo().getSlug()));
        } else {
            product.setSeoTitle(null);
            product.setSeoDescription(null);
            product.setSeoKeywords(null);
            product.setSeoSlug(null);
        }

        Product saved = productRepository.save(product);

        List<ProductSize> variantRows = mergeVariants(saved, request.getVariants(), request.getPrice());
        int totalStock = variantRows.stream().mapToInt(v -> v.getStock() == null ? 0 : v.getStock()).sum();
        log.info("Total stock calculated: {}", totalStock);

        List<ProductImage> oldImages = productImageRepository.findByProductId(saved.getId());
        List<ProductImage> imageRows = buildImageRows(request, saved);
        Set<String> retainedUrls = imageRows.stream()
                .map(ProductImage::getImageUrl)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (ProductImage oldImage : oldImages) {
            String oldUrl = oldImage.getImageUrl();
            if (oldUrl != null && !retainedUrls.contains(oldUrl)) {
                storageService.deleteIfManaged(oldUrl);
            }
        }
        if (!oldImages.isEmpty()) {
            productImageRepository.deleteAll(oldImages);
        }
        if (!imageRows.isEmpty()) {
            try {
                TransactionTemplate tx = new TransactionTemplate(transactionManager);
                tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                List<ProductImage> rowsToSave = List.copyOf(imageRows);
                tx.executeWithoutResult(status -> productImageRepository.saveAllAndFlush(rowsToSave));
            } catch (Exception e) {
                log.error("Image upload failed", e);
                imageRows.clear();
            }
        }
        return toProductResponse(saved, variantRows, imageRows);
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));

        String newSlug = generateSlug(request.getName());

        if (!product.getSlug().equals(newSlug) &&
                productRepository.existsBySlug(newSlug)) {
            throw new DuplicateResourceException("Product with same slug already exists");
        }

        product.setName(request.getName());
        product.setSlug(newSlug);
        product.setDescription(request.getDescription());
        product.setFabric(request.getFabric());
        product.setCategory(category);

        product.setBestSeller(Boolean.TRUE.equals(request.getBestSeller()));
        product.setNewArrival(Boolean.TRUE.equals(request.getNewArrival()));
        product.setRating(request.getRating());

        Product updated = productRepository.save(product);

        return ProductMapper.toResponse(updated, null);
    }

    @Override
    public ProductResponse getProduct(Long id) {

        Product product = productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        if (!product.getIsActive()) {
            throw new ResourceNotFoundException("Product not found");
        }
        String imageUrl = productImageRepository
                .findByProductIdAndIsPrimaryTrue(product.getId())
                .map(img -> img.getImageUrl())
                .orElse(null);

        return ProductMapper.toResponse(product, imageUrl);
    }

    @Override
    public List<ProductResponse> getAllProducts() {

        return productRepository.findByIsActiveTrue()
                .stream()
                .map(product -> {

                    String imageUrl = productImageRepository
                            .findByProductIdAndIsPrimaryTrue(product.getId())
                            .map(img -> img.getImageUrl())
                            .orElse(null);

                    return ProductMapper.toResponse(product, imageUrl);

                })
                .toList();
    }

    @Override
    public List<ProductResponse> getBestSellerProducts() {

        return productRepository.findByIsBestSellerTrueAndIsActiveTrue()
                .stream()
                .map(product -> {

                    String imageUrl = productImageRepository
                            .findByProductIdAndIsPrimaryTrue(product.getId())
                            .map(img -> img.getImageUrl())
                            .orElse(null);

                    return ProductMapper.toResponse(product, imageUrl);
                })
                .toList();
    }

    @Override
    public List<ProductResponse> getNewArrivalProducts() {

        return productRepository.findByIsNewArrivalTrueAndIsActiveTrue()
                .stream()
                .map(product -> {

                    String imageUrl = productImageRepository
                            .findByProductIdAndIsPrimaryTrue(product.getId())
                            .map(img -> img.getImageUrl())
                            .orElse(null);

                    return ProductMapper.toResponse(product, imageUrl);
                })
                .toList();
    }

    @Override
    public void deleteProduct(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        product.setIsActive(false);
        product.setStatus("Archived");

        productRepository.save(product);
    }

    private String generateSlug(String name) {

        return name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private Long parseCategoryId(Object rawCategoryId) {
        if (rawCategoryId == null) return null;
        if (rawCategoryId instanceof Number number) {
            return number.longValue();
        }
        String text = trimToNull(String.valueOf(rawCategoryId));
        if (text == null) return null;
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Category must be a valid number");
        }
    }

    private Size parseSize(String raw) {
        String val = trimToNull(raw);
        if (val == null) {
            throw new BadRequestException("Variant size is required");
        }
        try {
            return Size.valueOf(val.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid variant size: " + val);
        }
    }

    private String trimToNull(String input) {
        if (input == null) return null;
        String value = input.trim();
        return value.isEmpty() ? null : value;
    }

    private String defaultString(String input, String fallback) {
        return input == null ? fallback : input;
    }

    private List<ProductImage> buildImageRows(AdminProductCreateRequest request, Product saved) {
        List<ProductImage> imageRows = new ArrayList<>();
        if (request.getImages() == null) {
            return imageRows;
        }
        for (int i = 0; i < request.getImages().size(); i++) {
            AdminProductCreateRequest.ImageRequest img = request.getImages().get(i);
            if (img == null) continue;
            String url = trimToNull(img.getUrl());
            if (url == null) {
                url = trimToNull(img.getImageUrl());
            }
            if (url == null) continue;
            ProductImage row = new ProductImage();
            row.setProduct(saved);
            row.setImageUrl(url);
            row.setDisplayOrder(img.getOrder() != null ? img.getOrder() : (img.getPosition() != null ? img.getPosition() : i));
            row.setIsPrimary(Boolean.TRUE.equals(img.getIsPrimary()) || i == 0);
            imageRows.add(row);
        }
        return imageRows;
    }

    /**
     * Safely merges incoming variants into existing rows.
     * - updates by id when present
     * - creates rows for null/missing id
     * - deactivates cart-referenced removed rows
     * - deletes only rows that are absent and unreferenced
     */
    private List<ProductSize> mergeVariants(Product product,
                                            List<AdminProductCreateRequest.VariantRequest> incoming,
                                            BigDecimal defaultVariantPrice) {
        List<ProductSize> existing = productSizeRepository.findByProductId(product.getId());
        if (incoming == null) {
            return existing;
        }

        Map<Long, ProductSize> existingById = new HashMap<>();
        for (ProductSize row : existing) {
            if (row.getId() != null) {
                existingById.put(row.getId(), row);
            }
        }

        Set<Long> seenIds = new HashSet<>();
        Set<String> incomingUniqueKeys = new HashSet<>();
        List<ProductSize> toSave = new ArrayList<>();
        List<ProductSize> created = new ArrayList<>();

        for (AdminProductCreateRequest.VariantRequest req : incoming) {
            if (req == null) continue;

            Size size = parseSize(req.getSize());
            String color = ProductSizeMapper.normalizeColor(req.getColor());
            String uniqueKey = size.name() + "|" + color;
            if (!incomingUniqueKeys.add(uniqueKey)) {
                throw new BadRequestException("Duplicate variants in request for size/color: " + uniqueKey);
            }

            BigDecimal variantPrice = req.getVariantPrice() != null ? req.getVariantPrice() : defaultVariantPrice;
            if (variantPrice == null || variantPrice.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Variant price is required and must be greater than zero");
            }
            Integer stock = req.getStock() == null ? 0 : req.getStock();
            if (stock < 0) {
                throw new BadRequestException("Stock cannot be negative");
            }
            String colorHex = trimToNull(req.getColorHex());
            String sku = trimToNull(req.getSku());

            ProductSize target;
            if (req.getId() != null) {
                target = existingById.get(req.getId());
                if (target == null) {
                    throw new BadRequestException("Variant id " + req.getId() + " does not belong to this product");
                }
                seenIds.add(req.getId());
            } else {
                target = findByNaturalKey(existing, size, color);
                if (target != null) {
                    seenIds.add(target.getId());
                }
            }

            if (target == null) {
                ProductSize row = new ProductSize();
                row.setProduct(product);
                row.setSize(size);
                row.setColor(color);
                row.setColorHex(colorHex);
                row.setSku(sku);
                row.setVariantPrice(variantPrice);
                row.setStock(stock);
                row.setIsActive(true);
                created.add(row);
                continue;
            }

            if (hasVariantChanges(target, size, color, colorHex, sku, variantPrice, stock)) {
                target.setSize(size);
                target.setColor(color);
                target.setColorHex(colorHex);
                target.setSku(sku);
                target.setVariantPrice(variantPrice);
                target.setStock(stock);
                target.setIsActive(true);
                toSave.add(target);
            } else if (!Boolean.TRUE.equals(target.getIsActive())) {
                target.setIsActive(true);
                toSave.add(target);
            }
        }

        for (ProductSize row : existing) {
            Long rowId = row.getId();
            if (rowId == null || seenIds.contains(rowId)) {
                continue;
            }
            if (cartItemRepository.existsByProductSizeId(rowId)) {
                if (!Boolean.FALSE.equals(row.getIsActive())) {
                    row.setIsActive(false);
                    toSave.add(row);
                }
                continue;
            }
            productSizeRepository.delete(row);
        }

        if (!toSave.isEmpty()) {
            productSizeRepository.saveAll(toSave);
        }
        if (!created.isEmpty()) {
            productSizeRepository.saveAll(created);
        }

        return productSizeRepository.findByProductId(product.getId());
    }

    private ProductSize findByNaturalKey(List<ProductSize> existing, Size size, String color) {
        for (ProductSize row : existing) {
            if (row.getSize() == size && Objects.equals(ProductSizeMapper.normalizeColor(row.getColor()), color)) {
                return row;
            }
        }
        return null;
    }

    private boolean hasVariantChanges(ProductSize row,
                                      Size size,
                                      String color,
                                      String colorHex,
                                      String sku,
                                      BigDecimal variantPrice,
                                      Integer stock) {
        if (row.getSize() != size) return true;
        if (!Objects.equals(ProductSizeMapper.normalizeColor(row.getColor()), color)) return true;
        if (!Objects.equals(trimToNull(row.getColorHex()), colorHex)) return true;
        if (!Objects.equals(trimToNull(row.getSku()), sku)) return true;
        if (row.getVariantPrice() == null || row.getVariantPrice().compareTo(variantPrice) != 0) return true;
        return !Objects.equals(row.getStock(), stock);
    }

    private ProductResponse toProductResponse(Product product, List<ProductSize> variants, List<ProductImage> images) {
        String imageUrl = images.stream()
                .filter(ProductImage::getIsPrimary)
                .findFirst()
                .map(ProductImage::getImageUrl)
                .orElseGet(() -> images.isEmpty() ? null : images.get(0).getImageUrl());
        var categorySummary = product.getCategory() == null ? null : new com.aarah.backend.category.dto.CategorySummary(
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCategory().getSlug());
        var variantDtos = variants.stream()
                .map(ProductSizeMapper::toResponse)
                .toList();
        var imageDtos = images.stream()
                .map(img -> new ProductImageResponse(img.getId(), img.getImageUrl(), img.getIsPrimary(), img.getDisplayOrder()))
                .toList();
        int totalStock = variants.stream().mapToInt(v -> v.getStock() == null ? 0 : v.getStock()).sum();
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getShortDescription(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice(),
                product.getMrp(),
                product.getCostPrice(),
                product.getGstPercent(),
                product.getHsnCode(),
                product.getFabric(),
                categorySummary,
                product.getIsActive(),
                product.getStatus(),
                product.getFeatured(),
                product.getTags(),
                imageUrl,
                product.getBestSeller(),
                product.getNewArrival(),
                product.getRating(),
                totalStock,
                new ProductResponse.Seo(product.getSeoTitle(), product.getSeoDescription(), product.getSeoKeywords(), product.getSeoSlug()),
                variantDtos,
                imageDtos
        );
    }

    private AdminProductResponse toAdminResponse(Product product) {
        List<ProductSize> variants = productSizeRepository.findByProductId(product.getId());
        List<ProductImage> images = productImageRepository.findByProductId(product.getId());
        int totalStock = variants.stream().mapToInt(v -> v.getStock() == null ? 0 : v.getStock()).sum();
        var categorySummary = product.getCategory() == null ? null : new com.aarah.backend.category.dto.CategorySummary(
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCategory().getSlug());
        var variantDtos = variants.stream().map(ProductSizeMapper::toResponse).toList();
        var imageDtos = images.stream()
                .map(this::toAdminProductImageResponse)
                .toList();
        return new AdminProductResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getShortDescription(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice(),
                product.getMrp(),
                product.getCostPrice(),
                product.getGstPercent(),
                product.getHsnCode(),
                product.getFabric(),
                product.getStatus(),
                product.getFeatured(),
                product.getTags(),
                categorySummary,
                product.getIsActive(),
                product.getBestSeller(),
                product.getNewArrival(),
                product.getRating(),
                totalStock,
                new AdminProductResponse.Seo(product.getSeoTitle(), product.getSeoDescription(), product.getSeoKeywords(), product.getSeoSlug()),
                imageDtos,
                variantDtos
        );
    }

    @Override
    public Page<ProductResponse> storefrontProducts(String category, String search, String sortBy,
                                                    String size, String fabric, Boolean bestSeller,
                                                    Boolean newArrival, int page, int pageSize) {
        var spec = ProductSpecification.storefrontFilter(category, search, fabric, size, sortBy, bestSeller, newArrival);
        Page<Product> result = productRepository.findAll(spec, PageRequest.of(page, pageSize));
        return result.map(p -> ProductMapper.toResponse(p, resolveStorefrontPrimaryImageUrl(p.getId())));
    }

    private String resolveStorefrontPrimaryImageUrl(Long productId) {
        return productImageRepository.findByProductIdAndIsPrimaryTrue(productId)
                .map(img -> productMediaUrlService.productImageUrl(img.getId()))
                .orElseGet(() -> productImageRepository.findByProductId(productId).stream()
                        .findFirst()
                        .map(img -> productMediaUrlService.productImageUrl(img.getId()))
                        .orElse(null));
    }

    private ProductImageResponse toStorefrontProductImageResponse(ProductImage image) {
        String mediaUrl = productMediaUrlService.productImageUrl(image.getId());
        return new ProductImageResponse(
                image.getId(),
                mediaUrl,
                mediaUrl,
                image.getIsPrimary(),
                image.getDisplayOrder());
    }

    private ProductImageResponse toAdminProductImageResponse(ProductImage image) {
        return new ProductImageResponse(
                image.getId(),
                image.getImageUrl(),
                adminMediaUrlService.resolveProductImageMediaUrl(image),
                image.getIsPrimary(),
                image.getDisplayOrder());
    }

    @Override
    public StorefrontProductDetailResponse getStorefrontProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseGet(() -> {
                    try {
                        Long id = Long.parseLong(slug);
                        return productRepository.findById(id).orElse(null);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                });

        if (product == null || !Boolean.TRUE.equals(product.getIsActive())) {
            throw new ResourceNotFoundException("Product not found");
        }
        String imageUrl = resolveStorefrontPrimaryImageUrl(product.getId());
        ProductResponse summary = ProductMapper.toResponse(product, imageUrl);
        List<ProductSize> activeVariants = productSizeRepository.findByProductIdAndIsActiveTrue(product.getId());
        List<Long> variantIds = activeVariants.stream().map(ProductSize::getId).toList();
        java.util.Map<Long, List<VariantImageResponse>> imageMap = variantImageRepository.findByVariantIdIn(variantIds)
                .stream()
                .sorted(java.util.Comparator
                        .comparing(VariantImage::getDisplayOrder)
                        .thenComparing(VariantImage::getId))
                .collect(java.util.stream.Collectors.groupingBy(
                        row -> row.getVariant().getId(),
                        java.util.stream.Collectors.mapping(
                                row -> new VariantImageResponse(
                                        row.getId(),
                                        row.getImageUrl(),
                                        row.getIsPrimary(),
                                        row.getDisplayOrder()),
                                java.util.stream.Collectors.toList()
                        )));

        var variants = activeVariants.stream()
                .map(ProductSizeMapper::toResponse)
                .peek(v -> v.setImages(imageMap.getOrDefault(v.getId(), List.of())))
                .toList();
        var images = productImageRepository.findByProductId(product.getId())
                .stream()
                .map(this::toStorefrontProductImageResponse)
                .toList();
        return new StorefrontProductDetailResponse(summary, variants, images);
    }

    @Override
    public List<AdminProductResponse> listAllProductsForAdmin(Long categoryId) {
        List<Product> products;

        if (categoryId != null) {
            products = productRepository.findByCategoryId(categoryId);
        } else {
            products = productRepository.findAll();
        }

        return products
                .stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Override
    public AdminProductResponse getAdminProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return toAdminResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse patchProduct(ProductPatchRequest request) {
        Product product = productRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        if (request.getName() != null) {
            String newSlug = generateSlug(request.getName());
            if (!product.getSlug().equals(newSlug) && productRepository.existsBySlug(newSlug)) {
                throw new DuplicateResourceException("Product with same slug already exists");
            }
            product.setName(request.getName());
            product.setSlug(newSlug);
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getFabric() != null) {
            product.setFabric(request.getFabric());
        }
        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            product.setCategory(category);
        }
        if (request.getIsActive() != null) {
            product.setIsActive(request.getIsActive());
        }
        if (request.getBestSeller() != null) {
            product.setBestSeller(request.getBestSeller());
        }
        if (request.getNewArrival() != null) {
            product.setNewArrival(request.getNewArrival());
        }
        if (request.getRating() != null) {
            product.setRating(request.getRating());
        }

        Product updated = productRepository.save(product);
        String imageUrl = productImageRepository
                .findByProductIdAndIsPrimaryTrue(updated.getId())
                .map(ProductImage::getImageUrl)
                .orElse(null);
        return ProductMapper.toResponse(updated, imageUrl);
    }
}
