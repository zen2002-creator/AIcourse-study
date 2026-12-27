package com.example.taskapp;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** ユーザー登録 API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    record RegisterRequest(
            @Pattern(regexp = "[A-Za-z0-9_]{3,30}", message = "ユーザー名は3〜30文字の半角英数字と_で入力してください")
            String username,
            // 半角英数字と記号（空白を除く）。72文字は BCrypt が扱える上限
            @NotNull(message = "パスワードは8〜72文字の半角英数字と記号で入力してください")
            @Pattern(regexp = "[!-~]{8,72}", message = "パスワードは8〜72文字の半角英数字と記号で入力してください")
            String password) {
        RegisterRequest {
            username = username == null ? "" : username.strip();
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request.username(), request.password());
    }
}
