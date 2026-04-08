package com.urlshortener.model.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UrlResponse {
    private String shortUrl;
    private String longUrl;
    private String expiredAt; // ISO-8601 string hoặc "Không giới hạn"
}
