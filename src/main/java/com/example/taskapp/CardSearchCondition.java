package com.example.taskapp;

import java.time.LocalDate;

/** カード検索の条件。null の項目は条件に使わない。 */
public record CardSearchCondition(String q, Long columnId, Boolean done, Integer priority,
                                  String labelColor, LocalDate dueBefore) {}
