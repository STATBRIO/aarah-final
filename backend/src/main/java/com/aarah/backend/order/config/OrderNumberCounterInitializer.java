package com.aarah.backend.order.config;

import com.aarah.backend.order.entity.OrderNumberCounter;
import com.aarah.backend.order.repository.OrderNumberCounterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Ensures the order number counter row exists before concurrent checkouts.
 */
@Component
public class OrderNumberCounterInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderNumberCounterInitializer.class);

    private final OrderNumberCounterRepository counterRepository;
    private final OrderNumberProperties properties;

    public OrderNumberCounterInitializer(OrderNumberCounterRepository counterRepository,
                                         OrderNumberProperties properties) {
        this.counterRepository = counterRepository;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (counterRepository.existsById(OrderNumberCounter.DEFAULT_KEY)) {
            return;
        }
        long start = Math.max(1L, properties.getStartValue());
        OrderNumberCounter counter = new OrderNumberCounter();
        counter.setCounterKey(OrderNumberCounter.DEFAULT_KEY);
        counter.setNextValue(start);
        try {
            counterRepository.save(counter);
            log.info("Order number counter initialized at next_value={}", start);
        } catch (DataIntegrityViolationException ex) {
            log.debug("Order number counter already created by another node");
        }
    }
}
