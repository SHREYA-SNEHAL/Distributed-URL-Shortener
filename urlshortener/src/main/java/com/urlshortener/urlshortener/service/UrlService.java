package com.urlshortener.urlshortener.service;

import com.urlshortener.urlshortener.model.Url;
import com.urlshortener.urlshortener.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlService {

    private final UrlRepository urlRepository;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String BASE62 = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String CACHE_PREFIX = "url:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    public String shortenUrl(String originalUrl) {
        String shortCode = generateShortCode();

        while (urlRepository.findByShortCode(shortCode).isPresent()) {
            shortCode = generateShortCode();
        }

        Url url = new Url();
        url.setOriginalUrl(originalUrl);
        url.setShortCode(shortCode);
        urlRepository.save(url);

        // Write to Redis cache immediately after saving
        redisTemplate.opsForValue().set(CACHE_PREFIX + shortCode, originalUrl, CACHE_TTL);
        log.info("Saved to DB and cached: {} -> {}", shortCode, originalUrl);

        return shortCode;
    }

    public Optional<String> getOriginalUrl(String shortCode) {
        String cacheKey = CACHE_PREFIX + shortCode;

        // 1. Check Redis first
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.info("Cache HIT for: {}", shortCode);
            return Optional.of(cached);
        }

        // 2. Cache MISS — go to PostgreSQL
        log.info("Cache MISS for: {}", shortCode);
        Optional<String> result = urlRepository.findByShortCode(shortCode)
                .map(Url::getOriginalUrl);

        // 3. Store in Redis so next request is a cache hit
        result.ifPresent(url ->
            redisTemplate.opsForValue().set(cacheKey, url, CACHE_TTL)
        );

        return result;
    }

    private String generateShortCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            int index = (int) (Math.random() * BASE62.length());
            sb.append(BASE62.charAt(index));
        }
        return sb.toString();
    }
}