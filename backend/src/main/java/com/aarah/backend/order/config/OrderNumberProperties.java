package com.aarah.backend.order.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configurable order number format for new orders (e.g. ARH-1001).
 * Legacy timestamp-based numbers are never rewritten.
 */
@Component
@ConfigurationProperties(prefix = "order.number")
public class OrderNumberProperties {

    /** Public prefix shown to customers (default ARH). */
    private String prefix = "ARH";

    /** First sequence value assigned to a new order (default 1000 → ARH-1000). */
    private long startValue = 1000L;

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    public long getStartValue() {
        return startValue;
    }

    public void setStartValue(long startValue) {
        this.startValue = startValue;
    }
}
