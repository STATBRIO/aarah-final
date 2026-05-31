package com.aarah.backend.order.service;

import com.aarah.backend.order.config.OrderNumberProperties;
import com.aarah.backend.order.entity.OrderNumberCounter;
import com.aarah.backend.order.repository.OrderNumberCounterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates unique, short public order numbers for new orders only.
 * Existing historical order numbers are never modified.
 */
@Service
public class OrderNumberGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(OrderNumberGeneratorService.class);

    private final OrderNumberCounterRepository counterRepository;
    private final OrderNumberProperties properties;

    public OrderNumberGeneratorService(OrderNumberCounterRepository counterRepository,
                                       OrderNumberProperties properties) {
        this.counterRepository = counterRepository;
        this.properties = properties;
    }

    /**
     * @return next order number, e.g. {@code ARH-1001}
     */
    @Transactional
    public String generateOrderNumber() {
        String prefix = normalizePrefix(properties.getPrefix());
        OrderNumberCounter counter = counterRepository
                .findByCounterKeyForUpdate(OrderNumberCounter.DEFAULT_KEY)
                .orElseGet(this::createInitialCounter);

        long assigned = counter.getNextValue();
        counter.setNextValue(assigned + 1);
        counterRepository.save(counter);

        String orderNumber = prefix + "-" + assigned;
        log.debug("Generated order number {}", orderNumber);
        return orderNumber;
    }

    private OrderNumberCounter createInitialCounter() {
        long start = Math.max(1L, properties.getStartValue());
        OrderNumberCounter counter = new OrderNumberCounter();
        counter.setCounterKey(OrderNumberCounter.DEFAULT_KEY);
        counter.setNextValue(start);
        log.info("Initialized order number counter at next_value={}", start);
        return counterRepository.save(counter);
    }

    private static String normalizePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "ARH";
        }
        return prefix.trim().toUpperCase();
    }
}
