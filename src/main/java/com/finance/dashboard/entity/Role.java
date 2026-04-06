package com.finance.dashboard.entity;

/**
 * Defines all roles available in the Finance Dashboard system.
 *
 * Role hierarchy (inspired by Razorpay admin dashboard model):
 *
 * SUPER_ADMIN   → Full system access, can manage roles, configurations
 * ADMIN         → Full CRUD on records and users within their scope
 * FINANCE_MANAGER → Approve/reject transactions, manage budgets
 * ANALYST       → View all data, generate reports, access insights
 * ACCOUNTANT    → Create/edit financial records, no user management
 * AUDITOR       → Read-only access to all records including audit logs
 * VIEWER        → Read-only access to dashboard summaries
 *
 * This hierarchy mirrors how real fintech dashboards segment internal roles.
 */
public enum Role {

    /**
     * Supreme authority. Can manage all users, roles, system config.
     * Maps to "Owner" in Razorpay terminology.
     */
    SUPER_ADMIN,

    /**
     * Administrative control over users and financial records.
     * Cannot change system-level configurations (restricted to SUPER_ADMIN).
     */
    ADMIN,

    /**
     * Finance-focused manager who approves transactions, sets budgets,
     * and manages category limits. Cannot manage users.
     */
    FINANCE_MANAGER,

    /**
     * Data analyst with full read access. Can generate insights and export
     * reports. Cannot create or modify records.
     */
    ANALYST,

    /**
     * Accountant who creates and edits financial records.
     * Cannot approve records or manage users.
     */
    ACCOUNTANT,

    /**
     * Compliance auditor with immutable read-only access.
     * Can view all records and audit logs but cannot make any changes.
     */
    AUDITOR,

    /**
     * Basic viewer. Can only see dashboard summary data.
     * Intended for executives who need high-level overviews.
     */
    VIEWER
}
