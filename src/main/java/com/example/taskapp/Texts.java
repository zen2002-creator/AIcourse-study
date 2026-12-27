package com.example.taskapp;

/** 入力の前後の空白を除く。文字数の検証は、除いたあとの文字に対して行う。 */
final class Texts {
    private Texts() {}

    /** 必須の項目。なければ空文字（検証で弾く）。 */
    static String required(String value) { return value == null ? "" : value.trim(); }

    /** 任意の項目。空なら null。 */
    static String optional(String value) {
        String text = required(value);
        return text.isEmpty() ? null : text;
    }
}
