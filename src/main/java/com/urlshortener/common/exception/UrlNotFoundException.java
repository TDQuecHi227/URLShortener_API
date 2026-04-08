package com.urlshortener.common.exception;

public class UrlNotFoundException extends RuntimeException {
    public UrlNotFoundException(String shortCode) {
        super("Không tìm thấy URL với mã rút gọn: " + shortCode);
    }
}
