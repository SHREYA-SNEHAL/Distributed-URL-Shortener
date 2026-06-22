package com.urlshortener.urlshortener.controller;
import com.urlshortener.urlshortener.dto.ShortenRequest;
import com.urlshortener.urlshortener.service.UrlService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class UrlController {
    private final UrlService urlService;

    // POST /api/shorten  →  { "originalUrl": "https://google.com" }
    @PostMapping("/api/shorten")
    public ResponseEntity<Map<String, String>> shorten(@RequestBody ShortenRequest request) {
        String shortCode = urlService.shortenUrl(request.getOriginalUrl());
        return ResponseEntity.ok(Map.of(
            "shortCode", shortCode,
            "shortUrl", "http://localhost:8080/" + shortCode
        ));
    }

    // GET /{shortCode}  →  302 redirect to original URL
    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        return urlService.getOriginalUrl(shortCode)
                .map(url -> {
                    HttpHeaders headers = new HttpHeaders();
                    headers.add("Location", url);
                    return new ResponseEntity<Void>(headers, HttpStatus.FOUND); // 302
                })
                .orElse(ResponseEntity.notFound().build());
    }

}
