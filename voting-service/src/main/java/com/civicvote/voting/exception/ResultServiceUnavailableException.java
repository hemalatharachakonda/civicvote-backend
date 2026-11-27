package com.civicvote.voting.exception;

public class ResultServiceUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ResultServiceUnavailableException(String message) {
        super(message);
    }
}