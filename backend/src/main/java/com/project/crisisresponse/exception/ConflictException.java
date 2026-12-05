package com.project.crisisresponse.exception;

/** Thrown when a request conflicts with existing data (e.g. duplicate email). Maps to HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
