package com.urlshortener.common.exception;

public class UrlExpiredException extends RuntimeException {
    public UrlExpiredException(String shortCode) {
        super("Đường dẫn rút gọn đã hết hạn: " + shortCode);
    }
}
