package com.example.taskapp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.hamcrest.Matchers;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BoardApiTests {
    @Autowired MockMvc mvc;
    @Autowired CardRepository cards;
    @Autowired BoardColumnRepository columns;

    int col1, col2, col3; // 最初の3列の id

    @BeforeEach
    void columnIds() {
        var all = columns.findAllByOrderBySortOrderAsc();
        col1 = all.get(0).getId().intValue();
        col2 = all.get(1).getId().intValue();
        col3 = all.get(2).getId().intValue();
    }

    @Test
    void boardHasThreeColumns() throws Exception {
        mvc.perform(get("/api/board")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].name").value("未着手"));
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"   \"}")).andExpect(status().isBadRequest());
    }

    @Test
    void addMoveDoneDelete() throws Exception {
        int id = addCard("テスト");
        mvc.perform(put("/api/cards/" + id + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col2 + ",\"position\":0}")).andExpect(status().isOk());
        mvc.perform(put("/api/cards/" + id + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[1].cards[0].title").value("テスト"))
            .andExpect(jsonPath("$[1].cards[0].done").value(true));
        mvc.perform(delete("/api/cards/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/cards/" + id)).andExpect(status().isNotFound());
    }

    private int addCard(String title) throws Exception {
        String body = mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"" + title + "\"}")).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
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
    void cardDueDate() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"期限あり\",\"dueDate\":\"2026-01-05\"}"))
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
                .content("{\"columnId\":" + col1 + ",\"title\":\"x\",\"dueDate\":\"" + date + "\"}"))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"期限なし\",\"dueDate\":null}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].cards[1].dueDate").isEmpty());
    }

    @Test
    void cardLabel() throws Exception {
        String max = "あ".repeat(20);
        // 新しい色は名前が必要
        postLabel("\"labelColor\":\"blue\"").andExpect(status().isBadRequest());
        postLabel("\"labelColor\":\"blue\",\"label\":\"  \"").andExpect(status().isBadRequest());
        postLabel("\"labelColor\":\"red\",\"label\":\"x\"").andExpect(status().isBadRequest());
        postLabel("\"labelColor\":\"blue\",\"label\":\"" + max + "あ\"").andExpect(status().isBadRequest());
        postLabel("\"label\":\"文字だけ\"").andExpect(status().isBadRequest());
        mvc.perform(get("/api/labels")).andExpect(jsonPath("$.blue").doesNotExist());

        postLabel("\"labelColor\":\"blue\",\"label\":\" 仕事 \"").andExpect(status().isCreated())
            .andExpect(jsonPath("$.labelColor").value("blue"))
            .andExpect(jsonPath("$.label").value("仕事"));
        // 2枚目からは色だけでよい
        postLabel("\"labelColor\":\"blue\"").andExpect(status().isCreated())
            .andExpect(jsonPath("$.label").value("仕事"));
        mvc.perform(get("/api/labels")).andExpect(jsonPath("$.blue").value("仕事"));

        // 名前を変えると同じ色の全カードに反映する
        int id = addCard("b");
        editLabel(id, "\"labelColor\":\"blue\",\"label\":\"" + max + "\"").andExpect(status().isOk());
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].cards[*].label").value(Matchers.contains(max, max, max)));
        editLabel(id, "\"labelColor\":\"blue\",\"label\":\"" + max + "あ\"").andExpect(status().isBadRequest());

        // ラベルを消しても、色の名前は残る
        editLabel(id, "\"labelColor\":null,\"label\":null").andExpect(status().isOk());
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].cards[2].label").isEmpty())
            .andExpect(jsonPath("$[0].cards[2].labelColor").isEmpty());
        mvc.perform(get("/api/labels")).andExpect(jsonPath("$.blue").value(max));
    }

    @Test
    void labelWithoutColorIsKept() throws Exception {
        Card card = new Card((long) col1, "以前のカード", 0);
        card.setLabel("以前");
        int id = cards.save(card).getId().intValue();
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].cards[0].label").value("以前"))
            .andExpect(jsonPath("$[0].cards[0].labelColor").isEmpty());

        editLabel(id, "\"label\":\"以前\"").andExpect(status().isOk());
        editLabel(id, "\"label\":\"別の名前\"").andExpect(status().isBadRequest());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].cards[0].label").value("以前"));

        editLabel(id, "\"labelColor\":\"sky\",\"label\":\"新\"").andExpect(status().isOk());
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].cards[0].label").value("新"))
            .andExpect(jsonPath("$[0].cards[0].labelColor").value("sky"));
    }

    private ResultActions postLabel(String fields) throws Exception {
        return mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"a\"," + fields + "}"));
    }

    private ResultActions editLabel(int id, String fields) throws Exception {
        return mvc.perform(put("/api/cards/" + id).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\"," + fields + "}"));
    }

    @Test
    void cardDescription() throws Exception {
        String max = "あ".repeat(200);
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"a\",\"description\":\" 補足 \"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.description").value("補足"));
        int id = addCard("b");
        String url = "/api/cards/" + id;
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"description\":\"" + max + "\"}")).andExpect(status().isOk());
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"description\":\"" + max + "あ\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"x\",\"description\":\"" + max + "あ\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put(url + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(put(url + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col2 + ",\"position\":0}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].description").value(max));
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"b\",\"description\":\"   \"}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].description").isEmpty());
    }

    @Test
    void cardPriority() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"a\",\"priority\":3}"))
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
                .content("{\"columnId\":" + col1 + ",\"title\":\"x\",\"priority\":" + bad + "}"))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(put(url + "/done").contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}")).andExpect(status().isOk());
        mvc.perform(put(url + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col2 + ",\"position\":0}")).andExpect(status().isOk());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[1].cards[0].priority").value(1));
    }

    // 以下はデータを後に残さないよう、テストごとにロールバックする
    @Test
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
        mvc.perform(delete("/api/columns/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/board")).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(delete("/api/cards/" + cardId)).andExpect(status().isNotFound());
    }

    @Test
    void sortCards() throws Exception {
        // 「未着手」で a(低, 期限なし) b(高, 1/2) c(中, 1/1) d(高, 期限なし) を使う
        int a = addSortCard(col1, "a", 1, null);
        int b = addSortCard(col1, "b", 3, "2026-01-02");
        addSortCard(col1, "c", 2, "2026-01-01");
        addSortCard(col1, "d", 3, null);

        sort(col1, "\"due\"").andExpect(status().isOk());
        assertOrder(0, "c", "b", "a", "d");
        sort(col1, "\"priority\"").andExpect(status().isOk());
        assertOrder(0, "b", "d", "c", "a"); // 同じ優先度の b と d は直前の順

        // 追加と編集のあとは自動で並び直す
        addSortCard(col1, "e", 3, null);
        assertOrder(0, "b", "d", "e", "c", "a");
        mvc.perform(put("/api/cards/" + a).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"a\",\"priority\":3}")).andExpect(status().isOk());
        assertOrder(0, "b", "d", "e", "a", "c");

        // 同じ位置に落としても条件は変わらない
        move(b, col1, 0);
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].sortKey").value("priority"));
        // 入れ替えるとフリーになり、その後の追加は末尾
        move(b, col1, 4);
        mvc.perform(get("/api/board")).andExpect(jsonPath("$[0].sortKey").isEmpty());
        addSortCard(col1, "f", 3, null);
        assertOrder(0, "d", "e", "a", "c", "b", "f");
        // フリーを選んでも順番は変わらない
        sort(col1, "null").andExpect(status().isOk());
        assertOrder(0, "d", "e", "a", "c", "b", "f");

        // 別の列からの移動は、移動先の条件を保って自動で位置を決める。移動元の条件も変わらない
        sort(col1, "\"priority\"").andExpect(status().isOk());
        sort(col2, "\"priority\"").andExpect(status().isOk());
        int g = addSortCard(col2, "g", 1, null);
        addSortCard(col2, "h", 3, null);
        move(g, col1, 0);
        assertOrder(0, "d", "e", "a", "b", "f", "c", "g");
        assertOrder(1, "h");
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[0].sortKey").value("priority"))
            .andExpect(jsonPath("$[1].sortKey").value("priority"));

        sort(col1, "\"title\"").andExpect(status().isBadRequest());
        sort(999, "\"due\"").andExpect(status().isNotFound());
    }

    @Test
    void reorderCardsInColumn() throws Exception {
        addSortCard(col1, "a", 2, null);
        addSortCard(col1, "b", 2, null);
        int c = addSortCard(col1, "c", 2, null);
        int d = addSortCard(col1, "d", 2, null);

        move(d, col1, 0); // 先頭へ
        assertOrder(0, "d", "a", "b", "c");
        move(d, col1, 2); // 中間へ
        assertOrder(0, "a", "b", "d", "c");
        move(d, col1, 3); // 末尾へ
        assertOrder(0, "a", "b", "c", "d");
        move(c, col1, -5); // 範囲外は先頭・末尾
        assertOrder(0, "c", "a", "b", "d");
        move(c, col1, 99);
        assertOrder(0, "a", "b", "d", "c");

        mvc.perform(delete("/api/cards/" + d)).andExpect(status().isNoContent());
        assertOrder(0, "a", "b", "c");
    }

    private int addSortCard(int columnId, String title, int priority, String due) throws Exception {
        String dueJson = due == null ? "null" : "\"" + due + "\"";
        String body = mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + columnId + ",\"title\":\"" + title + "\",\"priority\":" + priority
                + ",\"dueDate\":" + dueJson + "}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions sort(int columnId, String keyJson) throws Exception {
        return mvc.perform(put("/api/columns/" + columnId + "/sort").contentType(MediaType.APPLICATION_JSON)
            .content("{\"sortKey\":" + keyJson + "}"));
    }

    private void move(int cardId, int columnId, int position) throws Exception {
        mvc.perform(put("/api/cards/" + cardId + "/move").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + columnId + ",\"position\":" + position + "}")).andExpect(status().isOk());
    }

    private void assertOrder(int column, String... titles) throws Exception {
        mvc.perform(get("/api/board"))
            .andExpect(jsonPath("$[" + column + "].cards[*].title").value(Matchers.contains(titles)));
    }

    @Test
    void invalidColumnOperationsAreRejected() throws Exception {
        for (String name : new String[] {"  ", "あ".repeat(51)}) {
            String json = "{\"name\":\"" + name + "\"}";
            mvc.perform(post("/api/columns").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
            mvc.perform(put("/api/columns/" + col1).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(put("/api/columns/999").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"x\"}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/columns/999")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/columns/" + col1)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/columns/" + col2)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/columns/" + col3)).andExpect(status().isBadRequest());
    }

    @Test
    void errorHasDetailForTheScreen() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"  \"}")).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("タスク名は1〜200文字で入力してください"));
        mvc.perform(delete("/api/cards/999999")).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("カードが見つかりません"));
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("入力の形式が正しくありません"));
    }

    @Test
    void lengthIsCountedAfterTrimAndLocationIsReturned() throws Exception {
        mvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON)
            .content("{\"columnId\":" + col1 + ",\"title\":\"  " + "a".repeat(200) + "  \"}"))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", Matchers.startsWith("/api/cards/")));
    }
}
