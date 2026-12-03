package com.examprep.scraper;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.util.List;

import static com.examprep.scraper.SarkariResultPageParser.*;

@Component
@ConditionalOnProperty(name = "sarkari.scraper.enabled", havingValue = "true")
class SarkariResultScraper {
    private static final Logger logger = LoggerFactory.getLogger(SarkariResultScraper.class);
    private static final String FEED_URL = "https://sarkariresult.com.cm/feed/";
    private static final String USER_AGENT = "ExamTaiyariPublicFeedImporter/1.0";
    private static final int REQUEST_TIMEOUT_MILLIS = 15_000;

    private final SarkariResultPageParser parser;
    private final ScrapedPostStore store;

    SarkariResultScraper(ScrapedPostStore store) {
        this.parser = new SarkariResultPageParser();
        this.store = store;
    }

    @Scheduled(
        initialDelayString = "${sarkari.scraper.initial-delay-ms:0}",
        fixedDelayString = "${sarkari.scraper.interval-ms:21600000}"
    )
    void scrapeLatestPosts() {
        List<FeedPost> posts;
        try {
            Document feed = request(FEED_URL).parser(org.jsoup.parser.Parser.xmlParser()).get();
            posts = parser.parseFeed(feed.outerHtml());
        } catch (IOException exception) {
            logger.error("Could not fetch the Sarkari Result RSS feed", exception);
            throw new IllegalStateException("Could not fetch the Sarkari Result RSS feed", exception);
        }

        int stored = 0;
        for (FeedPost post : posts) {
            try {
                validateSourceUrl(post.sourceUrl());
                Document page = request(post.sourceUrl()).get();
                store.save(post, parser.parsePage(page));
                stored++;
                Thread.sleep(1_000);
            } catch (IOException | IllegalArgumentException exception) {
                logger.warn("Skipping Sarkari Result post {}: {}", post.sourceUrl(), exception.getMessage());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Sarkari Result scraping was interrupted", exception);
            }
        }

        logger.info("Stored {} of {} recent Sarkari Result posts", stored, posts.size());
    }

    private Connection request(String url) {
        return Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(REQUEST_TIMEOUT_MILLIS)
            .maxBodySize(2_000_000);
    }

    private void validateSourceUrl(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid RSS post URL", exception);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())
            || uri.getHost() == null
            || !SarkariResultPageParser.isSarkariResultHost(uri.getHost())) {
            throw new IllegalArgumentException("RSS post URL is outside the allowed source host");
        }
    }
}
