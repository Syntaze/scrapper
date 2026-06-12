package com.karen.scraper;

import java.util.List;

public record Post(
        String profileInput,
        String postUrl,
        String caption,
        String likes,
        String comments,
        String date,
        List<String> imageFiles,
        String scrapedAt
) {}
