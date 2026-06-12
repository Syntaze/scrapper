package com.karen.scraper;

public record Perfil(
        String profileInput,
        String profileUrl,
        String postsCount,
        String followersCount,
        String followingCount,
        String scrapedAt
) {}
