package com.example.taskapp;

import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ユーザーの新規登録。重複の確認とパスワードのハッシュ化を受け持つ。 */
@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public UserResponse register(String username, String password) {
        String name = username.toLowerCase(Locale.ROOT); // 大文字と小文字の違いは同じユーザー名とする
        if (users.existsByUsername(name)) throw conflict();
        try {
            User saved = users.saveAndFlush(new User(name, encoder.encode(password)));
            return new UserResponse(saved.getId(), saved.getUsername());
        } catch (DataIntegrityViolationException e) {
            throw conflict(); // 同時に同じ名前が登録された場合
        }
    }

    private static ConflictException conflict() {
        return new ConflictException("そのユーザー名は使われています");
    }
}
