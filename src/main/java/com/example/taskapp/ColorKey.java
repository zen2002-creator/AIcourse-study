package com.example.taskapp;

import java.util.Arrays;
import java.util.Locale;

/** ラベルに使える色。API と DB では小文字の名前を使う。 */
enum ColorKey {
    BLUE, GREEN, PURPLE, PINK, SKY;

    static boolean exists(String key) {
        return Arrays.stream(values()).anyMatch(c -> c.name().toLowerCase(Locale.ROOT).equals(key));
    }
}
