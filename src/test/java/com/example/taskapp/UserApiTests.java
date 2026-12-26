package com.example.taskapp;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserApiTests {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    @BeforeEach
    void clear() { users.deleteAll(); }

    private ResultActions register(String body) throws Exception {
        return mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String body(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    @Test
    void registersAndStoresOnlyHash() throws Exception {
        register(body("  Taro_1 ", "password123"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.username").value("taro_1"))
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        User saved = users.findAll().get(0);
        assertNotEquals("password123", saved.getPasswordHash());
        assertTrue(new BCryptPasswordEncoder().matches("password123", saved.getPasswordHash()));
    }

    @Test
    void duplicateNameIgnoringCaseIsConflict() throws Exception {
        register(body("taro", "password123")).andExpect(status().isCreated());
        register(body("TARO", "password456")).andExpect(status().isConflict());
        assertEquals(1, users.count());
    }

    @Test
    void acceptsBoundaryLengths() throws Exception {
        register(body("abc", "a".repeat(8))).andExpect(status().isCreated());
        register(body("a".repeat(30), "a".repeat(72))).andExpect(status().isCreated());
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        String[] bodies = {
            body("ab", "password123"), body("a".repeat(31), "password123"), body("たろう", "password123"),
            body("ta ro", "password123"), body("taro", "a".repeat(7)), body("taro", "a".repeat(73)),
            body("taro", "pass word1"), body("taro", "パスワード123"), "{\"username\":\"taro\"}", "{}",
        };
        for (String b : bodies) register(b).andExpect(status().isBadRequest());
        assertEquals(0, users.count());
    }
}
