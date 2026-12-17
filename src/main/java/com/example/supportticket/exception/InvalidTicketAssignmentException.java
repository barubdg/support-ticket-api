package com.example.supportticket.exception;

public class InvalidTicketAssignmentException extends RuntimeException {
    public InvalidTicketAssignmentException(String message) {
        super(message);
    }
}
