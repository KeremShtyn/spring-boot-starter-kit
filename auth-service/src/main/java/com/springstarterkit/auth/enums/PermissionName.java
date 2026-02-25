package com.springstarterkit.auth.enums;

public enum PermissionName {
    // User management
    READ_USERS,
    WRITE_USERS,
    DELETE_USERS,

    // Product (example-service) permissions
    READ_PRODUCTS,
    WRITE_PRODUCTS,
    DELETE_PRODUCTS,

    // Admin
    MANAGE_ROLES,
    VIEW_AUDIT_LOGS,
    MANAGE_SETTINGS
}
