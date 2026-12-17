package com.example.taskapp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BoardApiTests {
    @Autowired MockMvc mvc;

    @Test
    void boardHasThreeColumns() throws Exception {
        mvc.perform(get("/api/board")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].name").value("未着手"));
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"   \"}")).andExpect(status().isBadRequest());
    }

    @Test
    void addMoveDoneDelete() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"テスト\"}")).andExpect(status().isCreated());
        mvc.perform(put("/api/cards/1/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":2,\"position\":0}")).andExpect(status().isOk());
        mvc.perform(put("/api/cards/1/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[1].cards[0].title").value("テスト"))
            .andExpect(jsonPath("$[1].cards[0].done").value(true));
        mvc.perform(delete("/api/cards/1")).andExpect(status().isOk());
        mvc.perform(delete("/api/cards/1")).andExpect(status().isNotFound());
    }
}
