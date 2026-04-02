package com.finance.dashboard.enums;

/**
 * Roles define the access tier for each user.
 *
 * VIEWER  → read-only access to dashboard data
 * ANALYST → read access + summary/insights endpoints
 * ADMIN   → full management of records and users
 */
public enum Role {
    VIEWER,
    ANALYST,
    ADMIN
}
