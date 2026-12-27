package com.example.taskapp;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;

/** 列の並び替え条件。API と DB では小文字の名前を使う。フリーは null で表し、ここには含めない。 */
enum SortKey {
    PRIORITY(Comparator.comparingInt(Card::getPriority).reversed()),
    DUE(Comparator.comparing(Card::getDueDate, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder())));

    private final Comparator<Card> comparator;

    SortKey(Comparator<Card> comparator) { this.comparator = comparator; }

    Comparator<Card> comparator() { return comparator; }

    /** key が null（フリー）や知らない名前なら空。 */
    static Optional<SortKey> from(String key) {
        return Arrays.stream(values()).filter(k -> k.name().toLowerCase(Locale.ROOT).equals(key)).findFirst();
    }
}
