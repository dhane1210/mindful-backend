package com.project.mindful.enums;

public enum UserStatus {
    PENDING,    // Waiting for admin approval (Default for DOCTOR)
    ACTIVE,     // Approved and can login
    REJECTED,   // Admin rejected the registration
    SUSPENDED   // Banned after being active
}