package com.example.taskapp;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** カードの追加で受け取る内容。 */
public record NewCard(
        @NotNull(message = "列が存在しません") Long columnId,
        @Size(min = 1, max = 200, message = "タスク名は1〜200文字で入力してください") String title,
        LocalDate dueDate,
        @Size(max = 20, message = "ラベルは20文字以内で入力してください") String label,
        String labelColor,
        @Size(max = 200, message = "説明文は200文字以内で入力してください") String description,
        @Min(value = 1, message = "優先度は1〜3で指定してください")
        @Max(value = 3, message = "優先度は1〜3で指定してください") Integer priority) {
    public NewCard {
        title = Texts.required(title);
        label = Texts.optional(label);
        description = Texts.optional(description);
    }
}
