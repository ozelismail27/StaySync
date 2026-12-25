package com.staysync.exception;

public class ReservationConflictException extends BusinessRuleException {
    public ReservationConflictException(String message) {
        super(message);
    }
}
