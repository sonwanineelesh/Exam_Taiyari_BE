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
import java.util.ArrayList;
import java.util.List;

import static com.examprep.scraper.SarkariResultPageParser.*;

@Component
@ConditionalOnProperty(name = "sarkari.scraper.enabled", havingValue = "true")
class SarkariResultScraper {
    private static final Logger logger = LoggerFactory.getLogger(SarkariResultScraper.class);
    private static final String FEED_URL = "https://sarkariresult.com.cm/feed/";
    private static final String USER_AGENT = "ExamTaiyariPublicFeedImporter/1.0";
    private static final int REQUEST_TIMEOUT_MILLIS = 15_000;
    private static final int MAX_NOTIFICATION_SIZE_BYTES = 5_000_000;

    private final SarkariResultPageParser parser;
    private final OfficialNotificationParser notificationParser;
    private final ScrapedPostStore store;

    SarkariResultScraper(ScrapedPostStore store) {
        this.parser = new SarkariResultPageParser();
        this.notificationParser = new OfficialNotificationParser();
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
                ScrapedPage scrapedPage = parser.parsePage(page);
                scrapedPage = addOfficialNotificationFacts(scrapedPage, post.sourceUrl());
                store.save(post, scrapedPage);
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

    private ScrapedPage addOfficialNotificationFacts(ScrapedPage page, String postUrl) {
        OutboundLink notification = page.links().stream()
            .filter(link -> "NOTIFICATION".equals(link.type()))
            .findFirst()
            .orElse(null);
        if (notification == null) {
            return page;
        }

        try {
            List<Fact> notificationFacts = notificationParser.parse(fetchNotification(notification.url()));
            if (notificationFacts.isEmpty()) {
                logger.warn("Official notification contained no extractable exam facts for {}", postUrl);
                return page;
            }

            List<Fact> combinedFacts = new ArrayList<>(page.facts());
            for (Fact fact : notificationFacts) {
                combinedFacts.add(new Fact(
                    "Official Notification - " + fact.sectionTitle(),
                    fact.label(),
                    fact.value(),
                    combinedFacts.size()
                ));
            }
            return new ScrapedPage(
                page.title(),
                page.publishedAt(),
                page.modifiedAt(),
                combinedFacts,
                page.links()
            );
        } catch (IOException | IllegalArgumentException exception) {
            logger.warn("Could not retrieve official notification for {}: {}", postUrl, exception.getMessage());
            return page;
        }
    }

    private byte[] fetchNotification(String url) throws IOException {
        URI notificationUri = validateNotificationUrl(url);
        Connection.Response response = notificationRequest(notificationUri.toString()).execute();
        if (response.statusCode() >= 300 && response.statusCode() < 400) {
            String location = response.header("Location");
            if (location == null || location.isBlank()) {
                throw new IOException("Official notification redirect has no location");
            }
            URI redirectUri = validateNotificationUrl(notificationUri.resolve(location).toString());
            if (!notificationUri.getHost().equalsIgnoreCase(redirectUri.getHost())) {
                throw new IOException("Official notification redirected to a different host");
            }
            response = notificationRequest(redirectUri.toString()).execute();
        }
        if (response.statusCode() != 200
            || !SarkariResultPageParser.isSarkariResultHost(response.url().getHost())) {
            throw new IOException("Official notification request returned HTTP " + response.statusCode());
        }

        byte[] bytes = response.bodyAsBytes();
        if (bytes.length < 5
            || bytes[0] != '%'
            || bytes[1] != 'P'
            || bytes[2] != 'D'
            || bytes[3] != 'F'
            || bytes[4] != '-') {
            throw new IOException("Official notification response is not a PDF");
        }
        return bytes;
    }

    private Connection notificationRequest(String url) {
        return request(url)
            .ignoreContentType(true)
            .maxBodySize(MAX_NOTIFICATION_SIZE_BYTES)
            .followRedirects(false);
    }

    private Connection request(String url) {
        return Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(REQUEST_TIMEOUT_MILLIS)
            .maxBodySize(2_000_000);
    }

    private URI validateNotificationUrl(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid official notification URL", exception);
        }
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
            || uri.getHost() == null
            || !SarkariResultPageParser.isSarkariResultHost(uri.getHost())
            || !uri.getPath().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("Official notification URL is outside the allowed PDF source");
        }
        return uri;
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
