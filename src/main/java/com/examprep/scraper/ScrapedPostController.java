package com.examprep.scraper;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/updates")
public class ScrapedPostController {
    private final ScrapedPostQueryService queryService;

    public ScrapedPostController(ScrapedPostQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping
    public List<ScrapedPostResponse> findLatest() {
        return queryService.findLatest();
    }

    @GetMapping("/{slug}")
    public ScrapedPostDetailResponse findBySlug(@PathVariable String slug) {
        return queryService.findBySlug(slug)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Scraped exam update not found: " + slug
            ));
    }
}
