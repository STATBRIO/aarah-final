package com.aarah.backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Single-row sequence for human-friendly order numbers (ARH-1001, ARH-1002, …).
 */
@Entity
@Table(name = "order_number_counter")
public class OrderNumberCounter {

    public static final String DEFAULT_KEY = "DEFAULT";

    @Id
    @Column(name = "counter_key", length = 32, nullable = false)
    private String counterKey = DEFAULT_KEY;

    /**
     * Next numeric suffix to assign. After assignment, this value is incremented.
     */
    @Column(name = "next_value", nullable = false)
    private long nextValue;

    public String getCounterKey() {
        return counterKey;
    }

    public void setCounterKey(String counterKey) {
        this.counterKey = counterKey;
    }

    public long getNextValue() {
        return nextValue;
    }

    public void setNextValue(long nextValue) {
        this.nextValue = nextValue;
    }
}
