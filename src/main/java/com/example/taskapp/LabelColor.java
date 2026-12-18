package com.example.taskapp;

import jakarta.persistence.*;

/** ラベルの色と、その名前。名前はここにだけ持ち、カードは色だけを持つ。 */
@Entity
@Table(name = "label_color")
public class LabelColor {
    @Id
    @Column(length = 10)
    private String color;
    @Column(nullable = false, length = 20)
    private String name;

    protected LabelColor() {}
    public LabelColor(String color, String name) {
        this.color = color; this.name = name;
    }

    public String getColor() { return color; }
    public String getName() { return name; }
}
