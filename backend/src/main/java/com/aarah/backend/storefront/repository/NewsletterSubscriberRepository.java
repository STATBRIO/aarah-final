package com.aarah.backend.storefront.repository;

import com.aarah.backend.storefront.entity.NewsletterSubscriber;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Newsletter subscriber persistence.
 */
public interface NewsletterSubscriberRepository extends JpaRepository<NewsletterSubscriber, Long> {

    boolean existsByEmailIgnoreCase(String email);
}
