package com.dailycodework.dreamshops.exceptions;

/** A well-formed request that breaks a business rule (e.g. ordering from an empty cart). */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
