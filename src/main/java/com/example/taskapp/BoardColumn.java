package com.example.taskapp;

import jakarta.persistence.*;

/** 列（未着手・作業中・完了）。COLUMN は SQL の予約語なのでテーブル名は board_column。 */
@Entity
@Table(name = "board_column")
public class BoardColumn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 50)
    private String name;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(name = "sort_key", length = 20)
    private String sortKey; // カードの並び替え条件。priority / due。フリーは null

    protected BoardColumn() {}
    public BoardColumn(String name, int sortOrder) { this.name = name; this.sortOrder = sortOrder; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public void setName(String name) { this.name = name; }
    public String getSortKey() { return sortKey; }
    public void setSortKey(String sortKey) { this.sortKey = sortKey; }
}
