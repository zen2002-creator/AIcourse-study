package com.example.taskapp;

import com.example.taskapp.BoardService.ColumnView;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** ボードとカード・列の操作 API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api")
public class BoardController {
    record SortKey(String sortKey) {}
    record NewCard(Long columnId, String title, LocalDate dueDate, String label, String labelColor, String description, Integer priority) {}
    record MoveCard(Long columnId, int position) {}
    record CardEdit(String title, LocalDate dueDate, String label, String labelColor, String description, Integer priority) {}
    record DoneFlag(boolean done) {}
    record ColumnName(String name) {}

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

    @PostMapping("/cards")
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse add(@RequestBody NewCard req) {
        return cards.add(req.columnId(), req.title(), req.dueDate(), req.label(), req.labelColor(),
            req.description(), req.priority());
    }

    @PutMapping("/cards/{id}")
    public void editCard(@PathVariable Long id, @RequestBody CardEdit req) {
        cards.edit(id, req.title(), req.dueDate(), req.label(), req.labelColor(), req.description(), req.priority());
    }

    @PutMapping("/cards/{id}/move")
    public void move(@PathVariable Long id, @RequestBody MoveCard req) {
        cards.move(id, req.columnId(), req.position());
    }

    @PutMapping("/cards/{id}/done")
    public void done(@PathVariable Long id, @RequestBody DoneFlag req) { cards.setDone(id, req.done()); }

    @DeleteMapping("/cards/{id}")
    public void delete(@PathVariable Long id) { cards.delete(id); }

    @PostMapping("/columns")
    @ResponseStatus(HttpStatus.CREATED)
    public ColumnView addColumn(@RequestBody ColumnName req) { return board.addColumn(req.name()); }

    @PutMapping("/columns/{id}/sort")
    public void sortColumn(@PathVariable Long id, @RequestBody SortKey req) { board.sortColumn(id, req.sortKey()); }

    @PutMapping("/columns/{id}")
    public void renameColumn(@PathVariable Long id, @RequestBody ColumnName req) { board.renameColumn(id, req.name()); }

    @DeleteMapping("/columns/{id}")
    public void deleteColumn(@PathVariable Long id) { board.deleteColumn(id); }
}
