package com.urlshortener.urlshortener.dto;

import lombok.Data;

@Data
public class ShortenRequest {
    private String originalUrl;
}
