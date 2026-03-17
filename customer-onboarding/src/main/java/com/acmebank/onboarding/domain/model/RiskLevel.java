package com.acmebank.onboarding.domain.model;

public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    DECLINED;

    public boolean isApproved() {
        return this != DECLINED;
    }
}
