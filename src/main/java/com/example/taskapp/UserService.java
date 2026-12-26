package com.example.taskapp;

import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** ユーザーの新規登録。入力の検証とパスワードのハッシュ化を受け持つ。 */
@Service
public class UserService {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,30}");
    /** 半角英数字と記号（空白を除く）。72文字は BCrypt が扱える上限。 */
    private static final Pattern PASSWORD = Pattern.compile("[!-~]{8,72}");

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UserRepository users) { this.users = users; }

    @Transactional
    public UserResponse register(String username, String password) {
        String name = username == null ? "" : username.strip();
        if (!USERNAME.matcher(name).matches()) {
            throw badRequest("ユーザー名は3〜30文字の半角英数字と_で入力してください");
        }
        if (password == null || !PASSWORD.matcher(password).matches()) {
            throw badRequest("パスワードは8〜72文字の半角英数字と記号で入力してください");
        }
        name = name.toLowerCase(Locale.ROOT); // 大文字と小文字の違いは同じユーザー名とする
        if (users.existsByUsername(name)) throw conflict();
        try {
            User saved = users.saveAndFlush(new User(name, encoder.encode(password)));
            return new UserResponse(saved.getId(), saved.getUsername());
        } catch (DataIntegrityViolationException e) {
            throw conflict(); // 同時に同じ名前が登録された場合
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "そのユーザー名は使われています");
    }
}
