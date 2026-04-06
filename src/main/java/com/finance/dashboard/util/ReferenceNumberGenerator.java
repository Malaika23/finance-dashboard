package com.finance.dashboard.util;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Generates human-readable reference numbers for financial records.
 *
 * Format: TXN-YYYY-XXXXXXXX
 * Example: TXN-2024-00000001
 *
 * Uses an AtomicLong counter seeded from the current timestamp to ensure
 * uniqueness within a single JVM instance. For multi-instance deployments,
 * this should be replaced with a database sequence or UUID-based generator.
 *
 * Assumption: single-instance deployment for this assessment.
 */
@Component
public class ReferenceNumberGenerator {

    private final AtomicLong counter = new AtomicLong(System.currentTimeMillis() % 100_000_000L);

    public String generate() {
        int year = LocalDate.now().getYear();
        long seq = counter.incrementAndGet();
        return String.format("TXN-%d-%08d", year, seq);
    }
}
