package com.aarah.backend.storefront.service;

/**
 * Newsletter service contract.
 */
public interface NewsletterService {

    /**
     * Subscribes an email.
     *
     * @param email subscriber email
     */
    void subscribe(String email);
}
