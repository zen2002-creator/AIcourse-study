package com.example.taskapp;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** カードの API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api/cards")
public class CardController {
    record MoveCard(Long columnId, int position) {}
    record DoneFlag(boolean done) {}

    private final CardService service;

    public CardController(CardService service) { this.service = service; }

    @GetMapping
    public List<CardResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long columnId,
            @RequestParam(required = false) Boolean done,
            @RequestParam(required = false)
            @Min(value = 1, message = "優先度は1〜3で指定してください")
            @Max(value = 3, message = "優先度は1〜3で指定してください") Integer priority,
            @RequestParam(required = false) String labelColor,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore) {
        return service.search(new CardSearchCondition(q, columnId, done, priority, labelColor, dueBefore));
    }

    /** 新しいタスクの登録。 */
    @PostMapping
    public ResponseEntity<CardResponse> add(@Valid @RequestBody NewCard req) {
        CardResponse card = service.add(req);
        return ResponseEntity.created(URI.create("/api/cards/" + card.id())).body(card);
    }

    @GetMapping("/{id}")
    public CardResponse get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    public void edit(@PathVariable Long id, @Valid @RequestBody CardEdit req) { service.edit(id, req); }

    @PutMapping("/{id}/move")
    public void move(@PathVariable Long id, @RequestBody MoveCard req) {
        service.move(id, req.columnId(), req.position());
    }

    @PutMapping("/{id}/done")
    public void done(@PathVariable Long id, @RequestBody DoneFlag req) { service.setDone(id, req.done()); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
