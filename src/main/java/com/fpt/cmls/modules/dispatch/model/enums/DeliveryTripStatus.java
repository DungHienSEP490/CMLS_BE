package com.fpt.cmls.modules.dispatch.model.enums;

public enum DeliveryTripStatus {
    ASSIGNED,
    ACCEPTED,
    IN_TRANSIT,
    DELIVERED,
    FAILED,
    CANCELLED;

    public boolean isTerminal() {
        return this == DELIVERED || this == FAILED || this == CANCELLED;
    }

    public boolean canTransitionTo(DeliveryTripStatus next) {
        if (next == null || this == next || isTerminal()) {
            return false;
        }
        return switch (this) {
            case ASSIGNED -> next == ACCEPTED || next == CANCELLED;
            case ACCEPTED -> next == IN_TRANSIT || next == CANCELLED;
            case IN_TRANSIT -> next == DELIVERED || next == FAILED;
            case DELIVERED, FAILED, CANCELLED -> false;
        };
    }
}
