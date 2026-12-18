package com.example.taskapp;

import jakarta.persistence.*;
import java.time.LocalDate;
import org.hibernate.annotations.ColumnDefault;

/** カード。どの列に属するか（columnId）と、列内の順番（sortOrder）を持つ。 */
@Entity
@Table(name = "card")
public class Card {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "column_id", nullable = false)
    private Long columnId;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(name = "is_done", nullable = false)
    private boolean done;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(name = "due_date")
    private LocalDate dueDate; // 期限なしは null
    @Column(length = 20)
    private String label; // 色のない（以前からの）ラベル。なければ null
    @Column(name = "label_color", length = 10)
    private String labelColor; // ラベルの色。名前は LabelColor が持つ
    @Column(nullable = false)
    @ColumnDefault("2") // 既存のカードは「中」になる
    private int priority = 2; // 1=低、2=中、3=高

    @Column(length = 200)
    private String description; // 説明なしは null

    protected Card() {}
    public Card(Long columnId, String title, int sortOrder) {
        this.columnId = columnId; this.title = title; this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public Long getColumnId() { return columnId; }
    public String getTitle() { return title; }
    public boolean isDone() { return done; }
    public int getSortOrder() { return sortOrder; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getLabelColor() { return labelColor; }
    public void setLabelColor(String labelColor) { this.labelColor = labelColor; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public void setColumnId(Long columnId) { this.columnId = columnId; }
    public void setTitle(String title) { this.title = title; }
    public void setDone(boolean done) { this.done = done; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
