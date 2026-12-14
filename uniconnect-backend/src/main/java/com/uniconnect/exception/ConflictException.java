package com.uniconnect.exception;

/** The request is valid but clashes with the current state (slot already taken, role already booked). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
