package com.example.taskapp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Controller → Service に分けたあとも、画面用 API と検索 API が同じ規則・同じ形で動くことの確認。 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ServiceLayerApiTests {
    @Autowired MockMvc mvc;
    @Autowired CardRepository cards;
    @Autowired BoardColumnRepository columns;

    Long col;

    @BeforeEach
    void data() {
        cards.deleteAll();
        col = columns.findAllByOrderBySortOrderAsc().get(0).getId();
        Card c = new Card(col, "確認用", 0);
        c.setPriority(2);
        cards.save(c);
    }

    @Test void boardCardHasColumnIdAndMatchesSearch() throws Exception {
        mvc.perform(get("/api/board")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].cards[0].columnId").value(col.intValue()))
            .andExpect(jsonPath("$[0].cards[0].title").value("確認用"))
            .andExpect(jsonPath("$[0].cards[0].priority").value(2));
        mvc.perform(get("/api/cards")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].columnId").value(col.intValue()))
            .andExpect(jsonPath("$[0].title").value("確認用"));
    }

    @Test void typeMismatchIsBadRequest() throws Exception {
        mvc.perform(get("/api/cards").param("done", "maybe")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/cards").param("dueBefore", "2026-13-45")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/cards").param("columnId", "x")).andExpect(status().isBadRequest());
    }

    @Test void priorityAndColorRulesAreSameForReadAndWrite() throws Exception {
        mvc.perform(get("/api/cards").param("priority", "0")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col + ",\"title\":\"x\",\"priority\":0}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/cards").param("labelColor", "red")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col + ",\"title\":\"x\",\"labelColor\":\"red\",\"label\":\"a\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test void addedCardIsFoundBySearch() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col + ",\"title\":\"追加分\",\"priority\":3}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.columnId").value(col.intValue()));
        mvc.perform(get("/api/cards").param("q", "追加分")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }
}
