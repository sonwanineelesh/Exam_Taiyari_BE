package com.examprep.scraper;

import java.time.Instant;

public record ScrapedPostResponse(
    long id,
    String slug,
    String title,
    String sourceUrl,
    Instant publishedAt,
    String categories
) {
}
