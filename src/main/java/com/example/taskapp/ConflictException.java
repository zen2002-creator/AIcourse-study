package com.example.taskapp;

/** すでにあるものと重なる（HTTP では 409）。 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
