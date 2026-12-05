package com.project.crisisresponse.exception;

/** A request parameter is syntactically fine but not acceptable (e.g. sorting by an unknown field). Maps to HTTP 400. */
public class InvalidRequestException extends RuntimeException {

    private final String field;

    public InvalidRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
