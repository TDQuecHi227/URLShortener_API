package com.urlshortener.service.Impl;

import com.urlshortener.common.exception.UrlExpiredException;
import com.urlshortener.common.exception.UrlNotFoundException;
import com.urlshortener.common.utils.Base62Converter;
import com.urlshortener.model.dto.UrlRequest;
import com.urlshortener.model.dto.UrlResponse;
import com.urlshortener.model.entity.UrlEntity;
import com.urlshortener.repository.UrlEntityRepository;
import com.urlshortener.service.UrlEntityService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UrlEntityServiceImpl implements UrlEntityService {

    private final UrlEntityRepository urlEntityRepository;

    @Override
    @Transactional
    public UrlResponse shortenUrl(UrlRequest request) {
        String longUrl = normalizeUrl(request.getLongUrl());

        return urlEntityRepository.findByLongUrl(longUrl)
                .map(existing -> {
                    if (existing.getExpiredAt() != null && existing.getExpiredAt().isBefore(LocalDateTime.now())) {
                        return renewExistingUrl(existing, request.getExpiredAt());
                    }
                    return toResponse(existing, "http://localhost:8080/");
                })
                .orElseGet(() -> createNewShortUrl(longUrl, request.getExpiredAt()));
    }

    private UrlResponse renewExistingUrl(UrlEntity existing, Integer expiredAtSeconds) {
        LocalDateTime now = LocalDateTime.now();
        existing.setCreatedAt(now);
        if (expiredAtSeconds != null && expiredAtSeconds > 0) {
            existing.setExpiredAt(now.plusMinutes(expiredAtSeconds));
        } else {
            existing.setExpiredAt(null);
        }

        urlEntityRepository.save(existing);
        return toResponse(existing, "http://localhost:8080/");
    }

    @Override
    @Transactional
    public String getOriginalUrl(String shortCode) {
        UrlEntity entity = urlEntityRepository.findByShortUrl(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));
        if (entity.getExpiredAt() != null && entity.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new UrlExpiredException(shortCode);
        }
        entity.setClickCount(entity.getClickCount() + 1);
        urlEntityRepository.save(entity);

        return entity.getLongUrl();
    }

    private UrlResponse createNewShortUrl(String longUrl, Integer expiredAtSeconds) {
        LocalDateTime now = LocalDateTime.now();

        UrlEntity entity = new UrlEntity();
        entity.setLongUrl(longUrl);
        entity.setCreatedAt(now);

        if (expiredAtSeconds != null && expiredAtSeconds > 0) {
            entity.setExpiredAt(now.plusMinutes(expiredAtSeconds));
        }

        entity = urlEntityRepository.save(entity);

        String shortCode = Base62Converter.encode(entity.getId());
        entity.setShortUrl(shortCode);
        urlEntityRepository.save(entity);

        return toResponse(entity, "http://localhost:8080/");
    }

    private String normalizeUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new RuntimeException("URL không được để trống");
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return "https://" + url;
        }
        return url;
    }

    private UrlResponse toResponse(UrlEntity entity, String baseUrl) {
        String expiredAt = entity.getExpiredAt() != null
                ? entity.getExpiredAt().toString()
                : "Không giới hạn";

        return UrlResponse.builder()
                .shortUrl(baseUrl + entity.getShortUrl())
                .longUrl(entity.getLongUrl())
                .expiredAt(expiredAt)
                .build();
    }
}
