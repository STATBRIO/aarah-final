package com.aarah.backend.storefront.service.impl;

import com.aarah.backend.storefront.entity.NewsletterSubscriber;
import com.aarah.backend.storefront.repository.NewsletterSubscriberRepository;
import com.aarah.backend.storefront.service.NewsletterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default newsletter subscription implementation.
 */
@Service
public class NewsletterServiceImpl implements NewsletterService {

    private final NewsletterSubscriberRepository newsletterSubscriberRepository;

    public NewsletterServiceImpl(NewsletterSubscriberRepository newsletterSubscriberRepository) {
        this.newsletterSubscriberRepository = newsletterSubscriberRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void subscribe(String email) {
        if (newsletterSubscriberRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        NewsletterSubscriber s = new NewsletterSubscriber();
        s.setEmail(email.trim().toLowerCase());
        newsletterSubscriberRepository.save(s);
    }
}
