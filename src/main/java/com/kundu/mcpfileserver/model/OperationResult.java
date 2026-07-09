package com.kundu.mcpfileserver.model;

public sealed interface OperationResult<T> {

    String status();

    record Success<T>(String status, T data) implements OperationResult<T> {
    }

    record Failure<T>(String status, ErrorType errorType, String message, String path) implements OperationResult<T> {
    }

    static <T> OperationResult<T> success(T data) {
        return new Success<>("SUCCESS", data);
    }

    static <T> OperationResult<T> failure(ErrorType errorType, String message, String path) {
        return new Failure<>("FAILURE", errorType, message, path);
    }
}
