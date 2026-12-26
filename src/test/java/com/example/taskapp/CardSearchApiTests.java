package com.example.taskapp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CardSearchApiTests {
    @Autowired MockMvc mvc;
    @Autowired CardRepository cards;
    @Autowired LabelColorRepository labelColors;
    @Autowired BoardColumnRepository columns;

    Long col1, col2, idA;

    @BeforeEach
    void data() {
        cards.deleteAll();
        labelColors.deleteAll();
        labelColors.save(new LabelColor("blue", "仕事"));
        col1 = columns.findAllByOrderBySortOrderAsc().get(0).getId();
        col2 = columns.findAllByOrderBySortOrderAsc().get(1).getId();
        Card a = new Card(col1, "レポート資料", 0);
        a.setPriority(3); a.setDueDate(LocalDate.of(2026, 12, 25)); a.setLabelColor("blue");
        a.setDescription("Alpha_100%");
        idA = cards.save(a).getId();
        Card b = new Card(col1, "牛乳を買う", 1);
        b.setPriority(1);
        cards.save(b);
        Card c = new Card(col2, "Write TESTS", 0);
        c.setDone(true); c.setPriority(3);
        cards.save(c);
    }

    @Test void postAddsOneCardToTheList() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"columnId\":" + col1 + ",\"title\":\"新しいタスク\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("新しいタスク"));
        mvc.perform(get("/api/cards")).andExpect(jsonPath("$.length()").value(4));
    }

    @Test void postWithBlankTitleAddsNothing() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"columnId\":" + col1 + ",\"title\":\"  \"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/cards")).andExpect(jsonPath("$.length()").value(3));
    }

    @Test void noConditionReturnsAll() throws Exception {
        mvc.perform(get("/api/cards")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
    }

    @Test void keywordMatchesTitleCaseInsensitive() throws Exception {
        mvc.perform(get("/api/cards").param("q", "tests"))
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("Write TESTS"));
    }

    @Test void keywordMatchesDescriptionAndEscapesWildcards() throws Exception {
        mvc.perform(get("/api/cards").param("q", "_100%")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/cards").param("q", "%")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test void filtersByColumnDonePriorityLabelDue() throws Exception {
        mvc.perform(get("/api/cards").param("columnId", col1.toString())).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/cards").param("done", "true")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/cards").param("priority", "3")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/cards").param("labelColor", "blue"))
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].label").value("仕事"));
        mvc.perform(get("/api/cards").param("dueBefore", "2026-12-25")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/cards").param("dueBefore", "2026-12-24")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test void combinedConditionsAreAnded() throws Exception {
        mvc.perform(get("/api/cards").param("priority", "3").param("done", "false"))
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(idA));
    }

    @Test void noMatchReturnsEmptyArray() throws Exception {
        mvc.perform(get("/api/cards").param("q", "zzz")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test void getOneAndNotFound() throws Exception {
        mvc.perform(get("/api/cards/" + idA)).andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("レポート資料")).andExpect(jsonPath("$.columnId").value(col1));
        mvc.perform(get("/api/cards/999999")).andExpect(status().isNotFound());
    }

    @Test void invalidValuesAreRejected() throws Exception {
        mvc.perform(get("/api/cards").param("priority", "9")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/cards").param("labelColor", "red")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/cards").param("dueBefore", "abc")).andExpect(status().isBadRequest());
    }
}
