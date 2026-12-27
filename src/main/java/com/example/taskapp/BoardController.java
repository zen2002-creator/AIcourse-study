package com.example.taskapp;

import com.example.taskapp.BoardService.ColumnView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** ボードとラベル一覧の取得、列の変更 API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api")
public class BoardController {
    record SortRequest(String sortKey) {}
    record ColumnName(@Size(min = 1, max = 50, message = "列名は1〜50文字で入力してください") String name) {
        ColumnName {
            name = Texts.required(name);
        }
    }

    private final BoardService board;
    private final CardService cards;

    public BoardController(BoardService board, CardService cards) {
        this.board = board;
        this.cards = cards;
    }

    @GetMapping("/board")
    public List<ColumnView> board() { return board.board(); }

    /** 名前を登録した色の一覧（色→名前）。 */
    @GetMapping("/labels")
    public Map<String, String> labels() { return cards.labels(); }

    @PostMapping("/columns")
    @ResponseStatus(HttpStatus.CREATED)
    public ColumnView addColumn(@Valid @RequestBody ColumnName req) { return board.addColumn(req.name()); }

    @PutMapping("/columns/{id}/sort")
    public void sortColumn(@PathVariable Long id, @RequestBody SortRequest req) { board.sortColumn(id, req.sortKey()); }

    @PutMapping("/columns/{id}")
    public void renameColumn(@PathVariable Long id, @Valid @RequestBody ColumnName req) {
        board.renameColumn(id, req.name());
    }

    @DeleteMapping("/columns/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteColumn(@PathVariable Long id) { board.deleteColumn(id); }
}
