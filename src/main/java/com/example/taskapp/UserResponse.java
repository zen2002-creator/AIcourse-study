package com.example.taskapp;

/** 返すユーザー。パスワードのハッシュは含めない。 */
public record UserResponse(Long id, String username) {}
