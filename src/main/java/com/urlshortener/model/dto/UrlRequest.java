package com.urlshortener.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UrlRequest {
    @NotBlank(message = "URL không được để trống")
    private String longUrl;

    @Min(value = 1, message = "Thời gian hết hạn phải lớn hơn 0 giây")
    private Integer expiredAt; // nullable = URL không có hạn sử dụng
}

