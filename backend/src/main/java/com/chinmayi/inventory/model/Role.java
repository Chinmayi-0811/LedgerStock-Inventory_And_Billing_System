package com.chinmayi.inventory.model;

/**
 * Application user roles for role-based access control.
 * ADMIN has full product management and billing access.
 * STAFF can view products, create invoices, download PDFs, and view reports.
 */
public enum Role {
    ADMIN,
    STAFF
}
