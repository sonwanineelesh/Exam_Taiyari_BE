package com.examprep.scraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;

import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class SarkariResultPageParser {
    private static final Set<String> IGNORED_LINK_HOSTS = Set.of(
        "whatsapp.com", "t.me", "youtube.com", "www.youtube.com", "play.google.com"
    );

    List<FeedPost> parseFeed(String xml) {
        Document feed = Jsoup.parse(xml, "", Parser.xmlParser());
        List<FeedPost> posts = new ArrayList<>();

        for (Element item : feed.select("item")) {
            String title = requiredText(item, "title");
            String url = requiredText(item, "link");
            String publishedAt = requiredText(item, "pubDate");
            List<String> categories = item.select("category").eachText().stream()
                .map(String::strip)
                .filter(category -> !category.isEmpty())
                .distinct()
                .toList();

            posts.add(new FeedPost(
                title,
                url,
                parseRssDate(publishedAt),
                categories
            ));
        }

        return List.copyOf(posts);
    }

    ScrapedPage parsePage(Document document) {
        Element titleElement = document.selectFirst("h1.entry-title");
        if (titleElement == null) {
            titleElement = document.selectFirst("h1");
        }
        if (titleElement == null || titleElement.text().isBlank()) {
            throw new IllegalArgumentException("Article page has no title");
        }

        Element content = document.selectFirst("article .entry-content");
        if (content == null) {
            content = document.selectFirst(".entry-content");
        }
        if (content == null) {
            content = document.selectFirst("main.site-main");
        }
        if (content == null) {
            throw new IllegalArgumentException("Article page has no entry content");
        }

        List<Fact> facts = new ArrayList<>();
        String sectionTitle = "Details";
        int factOrder = 0;
        for (Element element : content.select("h2,h3,h4,h5,h6,table,li")) {
            String tag = element.normalName();
            if (tag.matches("h[2-6]")) {
                if (!element.text().isBlank()) {
                    sectionTitle = element.text().strip();
                }
            } else if ("table".equals(tag)) {
                for (Element row : element.select("tr")) {
                    List<String> cells = row.children().stream()
                        .filter(cell -> "td".equals(cell.normalName()) || "th".equals(cell.normalName()))
                        .map(Element::text)
                        .map(String::strip)
                        .filter(value -> !value.isEmpty())
                        .toList();
                    if (cells.size() >= 2) {
                        if (row.text().toLowerCase(Locale.ROOT).contains("check official notification")) {
                            continue;
                        }
                        facts.add(new Fact(sectionTitle, cells.get(0), String.join(" | ", cells.subList(1, cells.size())), factOrder++));
                    }
                }
            } else if (element.parents().stream().noneMatch(parent -> "table".equals(parent.normalName()))) {
                Element listItem = element.clone();
                listItem.select("ul,ol").remove();
                String text = listItem.text().strip();
                if (!text.isEmpty()) {
                    int separator = text.indexOf(':');
                    String label = separator > 0 ? text.substring(0, separator).strip() : "Item";
                    String value = separator > 0 ? text.substring(separator + 1).strip() : text;
                    if (!value.isEmpty()) {
                        facts.add(new Fact(sectionTitle, label, value, factOrder++));
                    }
                }
            }
        }

        Instant publishedAt = readMetaDate(document, "article:published_time");
        if (publishedAt == null) {
            Element publishedTime = document.selectFirst("time.entry-date[datetime]");
            if (publishedTime != null) {
                publishedAt = parseIsoDate(publishedTime.attr("datetime"));
            }
        }

        Instant modifiedAt = readMetaDate(document, "article:modified_time");
        List<OutboundLink> links = content.select("a[href]").stream()
            .map(this::toOutboundLink)
            .filter(link -> link != null)
            .distinct()
            .toList();

        return new ScrapedPage(titleElement.text().strip(), publishedAt, modifiedAt, facts, links);
    }

    private OutboundLink toOutboundLink(Element anchor) {
        String url = anchor.absUrl("href").strip();
        if (url.isEmpty()) {
            return null;
        }

        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException exception) {
            return null;
        }
        String host = uri.getHost();
        boolean notification = isNotificationAnchor(anchor);
        if (host == null) {
            return null;
        }

        if (notification) {
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || !isSarkariResultHost(host)
                || !uri.getPath().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
                return null;
            }
        } else if (!"https".equalsIgnoreCase(uri.getScheme())
            || isSarkariResultHost(host)
            || IGNORED_LINK_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            return null;
        }

        String label = notification ? "Check Official Notification" : anchor.text().strip();
        if (label.isEmpty()) {
            label = uri.getPath();
        }

        String searchText = (label + " " + url).toLowerCase(Locale.ROOT);
        String type = notification ? "NOTIFICATION"
            : searchText.contains("apply") ? "APPLY"
            : searchText.contains("notification") ? "NOTIFICATION"
            : searchText.contains("official") ? "OFFICIAL"
            : "OTHER";
        return new OutboundLink(label, url, type);
    }

    private boolean isNotificationAnchor(Element anchor) {
        if (anchor.text().toLowerCase(Locale.ROOT).contains("check official notification")) {
            return true;
        }
        Element row = anchor.closest("tr");
        return row != null && row.select("th,td").stream()
            .anyMatch(cell -> cell.text().toLowerCase(Locale.ROOT).contains("check official notification"));
    }

    private Instant readMetaDate(Document document, String property) {
        Element meta = document.selectFirst("meta[property=" + property + "]");
        return meta == null || meta.attr("content").isBlank() ? null : parseIsoDate(meta.attr("content"));
    }

    private Instant parseRssDate(String value) {
        try {
            return DateTimeFormatter.RFC_1123_DATE_TIME.parse(value, Instant::from);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid RSS publication date: " + value, exception);
        }
    }

    private Instant parseIsoDate(String value) {
        try {
            return OffsetDateTime.parse(value, DateTimeFormatter.ISO_DATE_TIME).toInstant();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid article date: " + value, exception);
        }
    }

    private String requiredText(Element element, String selector) {
        Element child = element.selectFirst(selector);
        if (child == null || child.text().isBlank()) {
            throw new IllegalArgumentException("RSS item is missing " + selector);
        }
        return child.text().strip();
    }

    static boolean isSarkariResultHost(String host) {
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        return normalizedHost.equals("sarkariresult.com.cm")
            || normalizedHost.equals("www.sarkariresult.com.cm");
    }

    record FeedPost(String title, String sourceUrl, Instant publishedAt, List<String> categories) {
    }

    record Fact(String sectionTitle, String label, String value, int order) {
    }

    record OutboundLink(String label, String url, String type) {
    }

    record ScrapedPage(
        String title,
        Instant publishedAt,
        Instant modifiedAt,
        List<Fact> facts,
        List<OutboundLink> links
    ) {
    }
}
