package com.example.taskapp;

/** 対象が見つからない（HTTP では 404）。 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
