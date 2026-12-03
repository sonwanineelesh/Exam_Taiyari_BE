package com.examprep.scraper;

import java.time.Instant;
import java.util.List;

public record ScrapedPostDetailResponse(
    long id,
    String slug,
    String title,
    Instant publishedAt,
    String categories,
    List<Fact> facts
) {
    public record Fact(String sectionTitle, String label, String value) {
    }
}
