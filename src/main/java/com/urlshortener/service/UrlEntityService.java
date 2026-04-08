package com.urlshortener.service;

import com.urlshortener.model.dto.UrlRequest;
import com.urlshortener.model.dto.UrlResponse;

public interface UrlEntityService {
    /**
     * Tạo short URL từ long URL. Nếu long URL đã tồn tại, trả về code đã có.
     */
    UrlResponse shortenUrl(UrlRequest request);

    /**
     * Lấy original URL từ shortCode. Ném UrlNotFoundException hoặc UrlExpiredException.
     */
    String getOriginalUrl(String shortCode);
}

