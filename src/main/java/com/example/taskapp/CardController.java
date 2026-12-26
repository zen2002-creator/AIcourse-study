package com.example.taskapp;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** カードの読み取りと登録の API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api/cards")
public class CardController {
    record NewCard(Long columnId, String title, LocalDate dueDate, String label, String labelColor, String description, Integer priority) {}

    private final CardService service;

    public CardController(CardService service) { this.service = service; }

    @GetMapping
    public List<CardResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long columnId,
            @RequestParam(required = false) Boolean done,
            @RequestParam(required = false) Integer priority,
            @RequestParam(required = false) String labelColor,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore) {
        return service.search(new CardSearchCondition(q, columnId, done, priority, labelColor, dueBefore));
    }

    /** 新しいタスクの登録。本文の JSON が NewCard になり、検証と保存は Service が行う。 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse add(@RequestBody NewCard req) {
        return service.add(req.columnId(), req.title(), req.dueDate(), req.label(), req.labelColor(),
            req.description(), req.priority());
    }

    @GetMapping("/{id}")
    public CardResponse get(@PathVariable Long id) { return service.get(id); }
}
