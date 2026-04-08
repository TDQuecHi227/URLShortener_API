package com.urlshortener.controller;

import com.urlshortener.model.dto.UrlRequest;
import com.urlshortener.model.dto.UrlResponse;
import com.urlshortener.service.UrlEntityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.net.URI;

@RestController
@RequestMapping("/")
@RequiredArgsConstructor
public class UrlController {

    // ✅ Inject Interface, không phải Impl → tuân thủ Dependency Inversion Principle
    private final UrlEntityService urlEntityService;

    @PostMapping("/api/v1/shorten")
    public ResponseEntity<UrlResponse> createShortUrl(@Valid @RequestBody UrlRequest request) {
        UrlResponse response = urlEntityService.shortenUrl(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirectToOriginalUrl(@PathVariable String shortCode) {
        String longUrl = urlEntityService.getOriginalUrl(shortCode);
        return ResponseEntity.status(302).location(URI.create(longUrl)).build();
    }
}

