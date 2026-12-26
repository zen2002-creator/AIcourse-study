package com.example.taskapp;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** ユーザー登録 API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    record RegisterRequest(String username, String password) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody RegisterRequest request) {
        return service.register(request.username(), request.password());
    }
}
