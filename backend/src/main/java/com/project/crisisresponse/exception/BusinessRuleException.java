package com.project.crisisresponse.exception;

/** Thrown when a request is well-formed but violates a domain rule (e.g. illegal status transition). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
