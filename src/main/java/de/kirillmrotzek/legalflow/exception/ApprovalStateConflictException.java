package de.kirillmrotzek.legalflow.exception;

public class ApprovalStateConflictException extends RuntimeException {

    public ApprovalStateConflictException(String message) {
        super(message);
    }
}
