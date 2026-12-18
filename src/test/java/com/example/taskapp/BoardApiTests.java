package com.example.taskapp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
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
        int id = addCard("テスト");
        mvc.perform(put("/api/cards/" + id + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":2,\"position\":0}")).andExpect(status().isOk());
        mvc.perform(put("/api/cards/" + id + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[1].cards[0].title").value("テスト"))
            .andExpect(jsonPath("$[1].cards[0].done").value(true));
        mvc.perform(delete("/api/cards/" + id)).andExpect(status().isOk());
        mvc.perform(delete("/api/cards/" + id)).andExpect(status().isNotFound());
    }

    private int addCard(String title) throws Exception {
        String body = mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"" + title + "\"}")).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    @Transactional
    void editCardTitle() throws Exception {
        int id = addCard("変更前");
        mvc.perform(put("/api/cards/" + id).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\" 変更後 \"}")).andExpect(status().isOk());
        for (String title : new String[] {"  ", "あ".repeat(201)}) {
            mvc.perform(put("/api/cards/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"" + title + "\"}")).andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].cards[0].title").value("変更後"))
            .andExpect(jsonPath("$[0].cards[0].done").value(false));
        mvc.perform(put("/api/cards/999999").contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"x\"}")).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void cardDueDate() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"期限あり\",\"dueDate\":\"2026-01-05\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.dueDate").value("2026-01-05"));
        int id = addCard("期限なし");
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].cards[0].dueDate").value("2026-01-05"))
            .andExpect(jsonPath("$[0].cards[1].dueDate").isEmpty());

        String url = "/api/cards/" + id;
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"期限なし\",\"dueDate\":\"2026-12-31\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].cards[1].dueDate").value("2026-12-31"));
        for (String date : new String[] {"2026-02-30", "2026/01/05", "abc"}) {
            mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"x\",\"dueDate\":\"" + date + "\"}")).andExpect(status().isBadRequest());
            mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"columnId\":1,\"title\":\"x\",\"dueDate\":\"" + date + "\"}"))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"期限なし\",\"dueDate\":null}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].cards[1].dueDate").isEmpty());
    }

    @Test
    @Transactional
    void cardLabel() throws Exception {
        String max = "あ".repeat(20);
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"a\",\"label\":\" 仕事 \"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.label").value("仕事"));
        int id = addCard("b");
        String url = "/api/cards/" + id;
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"label\":\"" + max + "\"}")).andExpect(status().isOk());
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"label\":\"" + max + "あ\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"x\",\"label\":\"" + max + "あ\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put(url + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(put(url + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":2,\"position\":0}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].label").value(max));
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"label\":\"   \"}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].label").isEmpty());
    }

    @Test
    @Transactional
    void cardDescription() throws Exception {
        String max = "あ".repeat(200);
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"a\",\"description\":\" 補足 \"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.description").value("補足"));
        int id = addCard("b");
        String url = "/api/cards/" + id;
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"description\":\"" + max + "\"}")).andExpect(status().isOk());
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"description\":\"" + max + "あ\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"x\",\"description\":\"" + max + "あ\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put(url + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(put(url + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":2,\"position\":0}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].description").value(max));
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"description\":\"   \"}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].description").isEmpty());
    }

    @Test
    @Transactional
    void cardPriority() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":1,\"title\":\"a\",\"priority\":3}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.priority").value(3));
        int id = addCard("b");
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].cards[1].priority").value(2));
        String url = "/api/cards/" + id;
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"priority\":1}")).andExpect(status().isOk());
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\"}")).andExpect(status().isOk());
        for (int bad : new int[] {0, 4}) {
            mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"b\",\"priority\":" + bad + "}")).andExpect(status().isBadRequest());
            mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
                .content("{\"columnId\":1,\"title\":\"x\",\"priority\":" + bad + "}"))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(put(url + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(put(url + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":2,\"position\":0}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].priority").value(1));
    }

    // 以下はデータを後に残さないよう、テストごとにロールバックする
    @Test
    @Transactional
    void addRenameDeleteColumn() throws Exception {
        String body = mvc.perform(post("/api/columns").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\" 保留 \"}")).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        mvc.perform(put("/api/columns/" + id).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"レビュー\"}")).andExpect(status().isOk());
        String card = mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + id + ",\"title\":\"消えるカード\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int cardId = JsonPath.read(card, "$.id");
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[3].name").value("レビュー"))
            .andExpect(jsonPath("$[3].cards.length()").value(1));
        mvc.perform(delete("/api/columns/" + id)).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(delete("/api/cards/" + cardId)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void invalidColumnOperationsAreRejected() throws Exception {
        for (String name : new String[] {"  ", "あ".repeat(51)}) {
            String json = "{\"name\":\"" + name + "\"}";
            mvc.perform(post("/api/columns").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
            mvc.perform(put("/api/columns/1").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(put("/api/columns/999").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"x\"}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/columns/999")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/columns/1")).andExpect(status().isOk());
        mvc.perform(delete("/api/columns/2")).andExpect(status().isOk());
        mvc.perform(delete("/api/columns/3")).andExpect(status().isBadRequest());
    }
}
