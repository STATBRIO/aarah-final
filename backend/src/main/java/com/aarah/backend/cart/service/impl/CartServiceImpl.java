package com.aarah.backend.cart.service.impl;

import com.aarah.backend.cart.dto.CartItemRequest;
import com.aarah.backend.cart.dto.CartItemResponse;
import com.aarah.backend.cart.dto.CartResponse;
import com.aarah.backend.cart.dto.StorefrontCartLineRequest;
import com.aarah.backend.cart.dto.StorefrontCartRequest;
import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.entity.CartItem;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.cart.repository.CartRepository;
import com.aarah.backend.cart.service.CartService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductImage;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.util.ProductPricing;
import com.aarah.backend.product.repository.ProductImageRepository;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of CartService.
 * <p>
 * Handles all cart related business logic
 * including adding products, updating quantity,
 * and retrieving the user's cart.
 */
@Service
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductSizeRepository productSizeRepository;
    private final UserRepository userRepository;
    private final ProductImageRepository productImageRepository;
    private final String publicBaseUrl;

    public CartServiceImpl(CartRepository cartRepository,
                           CartItemRepository cartItemRepository,
                           ProductSizeRepository productSizeRepository,
                           UserRepository userRepository,
                           ProductImageRepository productImageRepository,
                           @Value("${app.public-base-url:http://localhost:8081}") String publicBaseUrl) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productSizeRepository = productSizeRepository;
        this.userRepository = userRepository;
        this.productImageRepository = productImageRepository;
        this.publicBaseUrl = publicBaseUrl == null ? "http://localhost:8081" : publicBaseUrl.replaceAll("/+$", "");
    }

    /**
     * Retrieves the authenticated user.
     */
    private User getCurrentUser() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /**
     * Adds a product size to the user's cart.
     *
     * <p>This method performs the following steps:
     *
     * <ul>
     *     <li>Retrieves the authenticated user.</li>
     *     <li>Fetches or creates the user's cart.</li>
     *     <li>Validates the requested product size.</li>
     *     <li>Ensures requested quantity does not exceed available stock.</li>
     *     <li>If the item already exists in the cart, quantity is increased.</li>
     *     <li>If not, a new cart item is created.</li>
     * </ul>
     *
     * @param request cart item request containing productSizeId and quantity
     * @return updated cart response
     */
    @Override
    public CartResponse addItemToCart(CartItemRequest request) {

        User user = getCurrentUser();

        Cart cart = cartRepository.findByUser(user).orElseGet(() -> cartRepository.save(new Cart(user)));

        ProductSize productSize = productSizeRepository.findById(request.getProductSizeId()).orElseThrow(() -> new ResourceNotFoundException("Product size not found"));

        // Check if this product size already exists in the cart.
        CartItem cartItem = cartItemRepository.findByCartAndProductSize(cart, productSize).orElse(null);

        //Calculate the new quantity the user is trying to set.
        int newQuantity = request.getQuantity();

        if (cartItem != null) {
            newQuantity = cartItem.getQuantity() + request.getQuantity();
        }

        //Validate stock availability.
        //Prevents adding more items than available stock.
        if (newQuantity > productSize.getStock()) {
            throw new BadRequestException("Requested quantity exceeds available stock");
        }

        //Update existing cart item OR create new one.
        if (cartItem != null) {
            cartItem.setQuantity(newQuantity);
        } else {
            cartItem = new CartItem(cart, productSize, request.getQuantity());
        }
        // Save cart item.
        cartItemRepository.save(cartItem);
        return buildCartResponse(cart);
    }

    /**
     * Retrieves the current user's cart.
     */
    @Override
    public CartResponse getMyCart() {

        User user = getCurrentUser();

        Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new ResourceNotFoundException("Cart not found"));

        return buildCartResponse(cart);
    }

    /**
     * Updates the quantity of an item in the user's cart.
     *
     * <p>
     * Security validation ensures that the cart item being modified
     * belongs to the authenticated user.
     *
     * @param cartItemId ID of the cart item
     * @param quantity   new quantity
     * @return updated cart response
     */
    @Override
    public CartResponse updateCartItem(Long cartItemId, Integer quantity) {

        User user = getCurrentUser();

        //Validate quantity and prevent setting it to zero or negative.
        if (quantity < 1) {
            throw new BadRequestException("Quantity must be at least 1");
        }
        CartItem cartItem = cartItemRepository.findById(cartItemId).orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        //Security check: ensure the cart item belongs to the current user.
        if (!cartItem.getCart().getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You are not authorized to modify this cart item");
        }

        cartItem.setQuantity(quantity);
        cartItemRepository.save(cartItem);

        return buildCartResponse(cartItem.getCart());
    }

    /**
     * Removes an item from the user's cart.
     * Ensures the cart item belongs to the authenticated user
     * before allowing deletion.
     *
     * @param cartItemId ID of the cart item
     */
    @Override
    public void removeCartItem(Long cartItemId) {

        User user = getCurrentUser();
        CartItem cartItem = cartItemRepository.findById(cartItemId).orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        //Security validation. Ensures that the user can only delete items from their own cart.
        if (!cartItem.getCart().getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You are not authorized to delete this cart item");
        }
        cartItemRepository.delete(cartItem);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public CartResponse syncStorefrontCart(StorefrontCartRequest body, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cart cart = cartRepository.findByUser(user).orElseGet(() -> cartRepository.save(new Cart(user)));
        List<CartItem> existingItems = cartItemRepository.findByCart(cart);
        Set<Long> seenVariantIds = new HashSet<>();

        for (StorefrontCartLineRequest line : body.getItems()) {
            ProductSize productSize = productSizeRepository.findById(line.getVariantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
            if (!productSize.getProduct().getIsActive() || !productSize.getIsActive()) {
                throw new BadRequestException("Variant is not available");
            }
            if (line.getQuantity() > productSize.getStock()) {
                throw new BadRequestException("Requested quantity exceeds available stock");
            }
            if (!seenVariantIds.add(productSize.getId())) {
                throw new BadRequestException("Duplicate variant entries are not allowed in cart payload");
            }
            CartItem row = cartItemRepository
                    .findByCartIdAndProductSizeId(cart.getId(), productSize.getId())
                    .orElseGet(() -> new CartItem(cart, productSize, line.getQuantity()));
            row.setQuantity(line.getQuantity());
            cartItemRepository.save(row);
        }

        for (CartItem old : existingItems) {
            Long variantId = old.getProductSize() != null ? old.getProductSize().getId() : null;
            if (variantId != null && !seenVariantIds.contains(variantId)) {
                cartItemRepository.delete(old);
            }
        }

        return buildCartResponse(cart);
    }

    /**
     * Builds the cart response DTO for the given cart.
     *
     * <p>
     * This method retrieves all cart items, maps them into
     * {@link CartItemResponse} objects, and calculates the
     * total cart amount.
     *
     * <p>
     * Optimization:
     * Instead of fetching the primary image for each product
     * individually (which causes N+1 queries), this method
     * retrieves all primary images in a single query and
     * maps them using a HashMap.
     *
     * This improves performance when carts contain multiple items.
     *
     * @param cart the cart entity
     * @return CartResponse containing cart items and total amount
     */
    private CartResponse buildCartResponse(Cart cart) {

        // Retrieve all items inside the cart
        List<CartItem> items = cartItemRepository.findByCart(cart);

          //Step 1: Collect all product IDs from cart items.
          //This allows fetching all thumbnails in one database query.

        List<Long> productIds = items.stream()
                .map(item -> item.getProductSize().getProduct().getId())
                .toList();


         //Step 2: Fetch primary images for all products at once.
         //Convert them into a map:
         //productId -> imageUrl

        Map<Long, String> thumbnailMap = buildThumbnailMap(productIds);

          //Step 3: Build CartItemResponse objects
        List<CartItemResponse> responses = items.stream()
                .map(item -> {

                    ProductSize productSize = item.getProductSize();
                    Product product = productSize.getProduct();

                    // Retrieve thumbnail from map
                    String thumbnail = thumbnailMap.get(product.getId());

                    BigDecimal unit = ProductPricing.unitPrice(productSize);

                    return new CartItemResponse(
                            item.getId(),
                            productSize.getId(),
                            product.getId(),
                            product.getSlug(),
                            product.getName(),
                            productSize.getSize().name(),
                            productSize.getColor(),
                            unit,
                            item.getQuantity(),
                            thumbnail
                    );

                }).toList();

         // Step 4: Calculate total cart amount

        BigDecimal total = responses.stream()
                .map(item -> item.getPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(responses, total);
    }

    private String normalizeImageUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String url = rawUrl.trim();
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        if (!url.startsWith("/")) {
            url = "/" + url;
        }
        return publicBaseUrl + url;
    }

    private Map<Long, String> buildThumbnailMap(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Map.of();
        }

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

        return productIds.stream()
                .distinct()
                .collect(Collectors.toMap(
                        pid -> pid,
                        pid -> {
                            ProductImage selected = primaryByProduct.get(pid);
                            if (selected == null) {
                                selected = firstByProduct.get(pid);
                            }
                            return selected == null ? null : normalizeImageUrl(selected.getImageUrl());
                        }
                ));
    }
}
