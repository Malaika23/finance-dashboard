package com.finance.dashboard.entity;

/**
 * Classifies a financial record as income or expense.
 * Kept as a simple two-value enum to allow clean aggregation
 * (sum all INCOME vs sum all EXPENSE to compute net balance).
 */
public enum TransactionType {
    INCOME,
    EXPENSE
}
