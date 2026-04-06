package com.finance.dashboard.entity;

/**
 * Lifecycle status of a financial transaction.
 *
 * Inspired by Razorpay's payment state machine:
 *   PENDING    → Record created, awaiting review/approval
 *   APPROVED   → Reviewed and confirmed by FINANCE_MANAGER or above
 *   REJECTED   → Declined during review
 *   VOIDED     → Previously approved record that has been invalidated
 *
 * PENDING is the default state on creation.
 * Only FINANCE_MANAGER, ADMIN, or SUPER_ADMIN can change status.
 */
public enum TransactionStatus {
    PENDING,
    APPROVED,
    REJECTED,
    VOIDED
}
