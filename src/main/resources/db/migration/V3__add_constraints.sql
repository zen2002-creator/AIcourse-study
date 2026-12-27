-- 存在しない列や色を指すカード、範囲外の優先度を DB でも防ぐ
ALTER TABLE card ADD CONSTRAINT fk_card_column FOREIGN KEY (column_id) REFERENCES board_column (id);
ALTER TABLE card ADD CONSTRAINT fk_card_label_color FOREIGN KEY (label_color) REFERENCES label_color (color);
ALTER TABLE card ADD CONSTRAINT ck_card_priority CHECK (priority BETWEEN 1 AND 3);

-- 列内のカードを順番に読むための索引
CREATE INDEX idx_card_column_id ON card (column_id, sort_order);
