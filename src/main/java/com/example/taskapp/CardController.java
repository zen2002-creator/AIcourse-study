package com.example.taskapp;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

/** カードの読み取り API。受け付けて Service に渡すだけ。 */
@RestController
@RequestMapping("/api/cards")
public class CardController {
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

    @GetMapping("/{id}")
    public CardResponse get(@PathVariable Long id) { return service.get(id); }
}
