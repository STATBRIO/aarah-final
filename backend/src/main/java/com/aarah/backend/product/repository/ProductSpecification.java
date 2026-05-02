package com.aarah.backend.product.repository;

import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.enums.Size;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA {@link Specification} helpers for storefront product listing.
 */
public final class ProductSpecification {

    private ProductSpecification() {
    }

    /**
     * Active products with optional category slug, text search, fabric, size, and sort.
     * Price sorting uses minimum {@code variantPrice} across active variants.
     */
    public static Specification<Product> storefrontFilter(
            String categorySlug,
            String search,
            String fabric,
            String size,
            String sortBy,
            Boolean bestSeller,
            Boolean newArrival) {

        return (root, query, cb) -> {
            if (query != null && size != null && !size.isBlank()) {
                query.distinct(true);
            }
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isTrue(root.get("isActive")));

            if (categorySlug != null && !categorySlug.isBlank()) {
                Join<Object, Object> cat = root.join("category", JoinType.INNER);
                p.add(cb.equal(cat.get("slug"), categorySlug.trim()));
            }

            if (fabric != null && !fabric.isBlank()) {
                p.add(cb.equal(cb.lower(root.get("fabric")), fabric.trim().toLowerCase()));
            }

            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("description")), like)
                ));
            }

            if (size != null && !size.isBlank()) {
                try {
                    Size sz = Size.valueOf(size.trim().toUpperCase());
                    Join<Product, ProductSize> szJoin = root.join("sizes", JoinType.INNER);
                    p.add(cb.equal(szJoin.get("size"), sz));
                    p.add(cb.isTrue(szJoin.get("isActive")));
                } catch (IllegalArgumentException ignored) {
                    p.add(cb.disjunction());
                }
            }

            if (bestSeller != null && bestSeller) {
                p.add(cb.isTrue(root.get("isBestSeller")));
            }

            if (newArrival != null && newArrival) {
                p.add(cb.isTrue(root.get("isNewArrival")));
            }

            if (query != null && Product.class.equals(query.getResultType())) {
                String s = sortBy == null ? "newest" : sortBy.trim().toLowerCase();
                switch (s) {
                    case "price_asc" -> orderByMinVariantPrice(query, cb, root, true);
                    case "price_desc" -> orderByMinVariantPrice(query, cb, root, false);
                    case "name" -> query.orderBy(cb.asc(root.get("name")));
                    default -> query.orderBy(cb.desc(root.get("createdAt")));
                }
            }

            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static void orderByMinVariantPrice(CriteriaQuery<?> query,
                                               CriteriaBuilder cb,
                                               Root<Product> root,
                                               boolean ascending) {
        Subquery<BigDecimal> minSq = query.subquery(BigDecimal.class);
        Root<ProductSize> psRoot = minSq.from(ProductSize.class);
        minSq.select(cb.min(psRoot.get("variantPrice")))
                .where(cb.and(
                        cb.equal(psRoot.get("product"), root),
                        cb.isTrue(psRoot.get("isActive"))
                ));
        if (ascending) {
            query.orderBy(cb.asc(minSq));
        } else {
            query.orderBy(cb.desc(minSq));
        }
    }
}
