package com.example.taskapp;

import java.time.LocalDate;
import java.util.Map;

/** 読み取り API が返すカード。 */
public record CardResponse(Long id, Long columnId, String title, boolean done, LocalDate dueDate,
                           String label, String labelColor, String description, int priority) {
    static CardResponse of(Card c, Map<String, String> colorNames) {
        String label = c.getLabelColor() == null ? c.getLabel() : colorNames.get(c.getLabelColor());
        return new CardResponse(c.getId(), c.getColumnId(), c.getTitle(), c.isDone(), c.getDueDate(),
            label, c.getLabelColor(), c.getDescription(), c.getPriority());
    }
}
