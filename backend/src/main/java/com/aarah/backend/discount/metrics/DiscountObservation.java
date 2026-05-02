package com.aarah.backend.discount.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Queryable counters (Micrometer tags + in-memory snapshot) plus structured logs.
 */
@Component
public class DiscountObservation {

    private static final Logger log = LoggerFactory.getLogger(DiscountObservation.class);

    private static final String NA = "n_a";

    private final MeterRegistry meterRegistry;
    private final ConcurrentHashMap<String, AtomicLong> mirror = new ConcurrentHashMap<>();

    public DiscountObservation(ObjectProvider<MeterRegistry> meterRegistryProvider) {
        this.meterRegistry = meterRegistryProvider.getIfAvailable(SimpleMeterRegistry::new);
    }

    public MeterRegistry getMeterRegistry() {
        return meterRegistry;
    }

    /** Snapshot of mirrored counters (aggregated keys include tags). */
    public Map<String, Long> snapshot() {
        return mirror.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().get()));
    }

    private static String tag(String s) {
        if (s == null) {
            return NA;
        }
        String t = s.replace('\n', ' ').replace('\r', ' ').trim();
        if (t.length() > 80) {
            t = t.substring(0, 80);
        }
        return t.isEmpty() ? NA : t;
    }

    private void bumpMirror(String baseKey, Tags tags) {
        StringBuilder k = new StringBuilder(baseKey);
        for (Tag t : tags) {
            k.append('|').append(t.getKey()).append('=').append(t.getValue());
        }
        mirror.computeIfAbsent(k.toString(), x -> new AtomicLong()).incrementAndGet();
    }

    public void recordDiscountApplied(String discountType, boolean freeShipping) {
        String t = tag(discountType);
        Tags tags = Tags.of(
                "type", t,
                "freeShipping", Boolean.toString(freeShipping));
        meterRegistry.counter("discount.applied", tags).increment();
        bumpMirror("discount_applied", tags);
        log.info("METRIC discount_applied type={} freeShipping={} (micrometer=discount.applied)", t, freeShipping);
    }

    /** Rejection without discount type context (e.g. unknown code). */
    public void recordDiscountRejected(String reason) {
        recordDiscountRejected(reason, NA);
    }

    public void recordDiscountRejected(String reason, String discountType) {
        String r = tag(reason);
        String dt = tag(discountType);
        Tags tags = Tags.of("reason", r, "type", dt);
        meterRegistry.counter("discount.rejected", tags).increment();
        bumpMirror("discount_rejected", tags);
        log.info("METRIC discount_rejected reason={} type={} (micrometer=discount.rejected)", r, dt);
    }

    public void recordUsageLimitExceeded(String discountType) {
        String t = tag(discountType);
        Tags tags = Tags.of("type", t);
        meterRegistry.counter("discount.usage_limit_exceeded", tags).increment();
        bumpMirror("usage_limit_exceeded", tags);
        log.info("METRIC usage_limit_exceeded type={} (micrometer=discount.usage_limit_exceeded)", t);
    }

    public void recordDuplicateRedemptionAttempt(String discountType) {
        String t = tag(discountType);
        Tags tags = Tags.of("type", t);
        meterRegistry.counter("discount.duplicate_redemption_attempt", tags).increment();
        bumpMirror("duplicate_redemption_attempt", tags);
        log.info("METRIC duplicate_redemption_attempt type={} (micrometer=discount.duplicate_redemption_attempt)", t);
    }

    public void recordReversal(String discountType) {
        String t = tag(discountType);
        Tags tags = Tags.of("type", t);
        meterRegistry.counter("discount.reversed", tags).increment();
        bumpMirror("discount_reversed", tags);
        log.info("METRIC discount_reversed type={} (micrometer=discount.reversed)", t);
    }
}
