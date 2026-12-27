package com.example.taskapp;

/** 依頼の内容が規則に合わない（HTTP では 400）。 */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) { super(message); }
}
