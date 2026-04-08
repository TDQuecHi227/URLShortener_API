package com.urlshortener.common.utils;

public class Base62Converter {
    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int BASE = CHARACTERS.length();

    public static String encode(long input) {
        if (input == 0)
            return String.valueOf(CHARACTERS.charAt(0));

        StringBuilder encodedString = new StringBuilder();
        while (input > 0) {
            encodedString.append(CHARACTERS.charAt((int) (input % BASE)));
            input /= BASE;
        }
        return encodedString.reverse().toString();
    }
}
