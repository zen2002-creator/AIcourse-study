package com.example.taskapp;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** 列が1つもないとき（初回起動）だけ、3列を作る。 */
@Component
public class DataInitializer implements CommandLineRunner {
    private final BoardColumnRepository columns;

    public DataInitializer(BoardColumnRepository columns) { this.columns = columns; }

    @Override
    public void run(String... args) {
        if (columns.count() == 0) {
            columns.save(new BoardColumn("未着手", 1));
            columns.save(new BoardColumn("作業中", 2));
            columns.save(new BoardColumn("完了", 3));
        }
    }
}
