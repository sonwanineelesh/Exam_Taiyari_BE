package com.examprep.scraper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.sql.Timestamp;
import java.util.List;

import static com.examprep.scraper.SarkariResultPageParser.*;

@Service
class ScrapedPostStore {
    private final JdbcTemplate jdbcTemplate;

    ScrapedPostStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    void save(FeedPost post, ScrapedPage page) {
        String slug = slugFrom(post.sourceUrl());
        Long postId = jdbcTemplate.queryForObject(
            """
            INSERT INTO scraped_post (slug, title, source_url, published_at, modified_at, scraped_at)
            VALUES (?, ?, ?, ?, ?, now())
            ON CONFLICT (source_url) DO UPDATE SET
                slug = EXCLUDED.slug,
                title = EXCLUDED.title,
                published_at = EXCLUDED.published_at,
                modified_at = EXCLUDED.modified_at,
                scraped_at = now()
            RETURNING id
            """,
            Long.class,
            slug,
            page.title(),
            post.sourceUrl(),
            timestamp(page.publishedAt() == null ? post.publishedAt() : page.publishedAt()),
            timestamp(page.modifiedAt())
        );

        jdbcTemplate.update("DELETE FROM scraped_post_category WHERE post_id = ?", postId);
        jdbcTemplate.update("DELETE FROM scraped_post_fact WHERE post_id = ?", postId);
        jdbcTemplate.update("DELETE FROM scraped_post_link WHERE post_id = ?", postId);

        post.categories().forEach(category -> jdbcTemplate.update(
            "INSERT INTO scraped_post_category (post_id, category_name) VALUES (?, ?)",
            postId,
            category
        ));

        List<Object[]> facts = page.facts().stream()
            .map(fact -> new Object[]{postId, fact.sectionTitle(), fact.label(), fact.value(), fact.order()})
            .toList();
        if (!facts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                """
                INSERT INTO scraped_post_fact (post_id, section_title, fact_label, fact_value, fact_order)
                VALUES (?, ?, ?, ?, ?)
                """,
                facts
            );
        }

        List<Object[]> links = page.links().stream()
            .map(link -> new Object[]{postId, link.label(), link.url(), link.type()})
            .toList();
        if (!links.isEmpty()) {
            jdbcTemplate.batchUpdate(
                """
                INSERT INTO scraped_post_link (post_id, link_label, link_url, link_type)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (post_id, link_url) DO NOTHING
                """,
                links
            );
        }
    }

    private String slugFrom(String sourceUrl) {
        String path = URI.create(sourceUrl).getPath();
        String trimmedPath = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
        int lastSlash = trimmedPath.lastIndexOf('/');
        if (lastSlash < 0 || lastSlash == trimmedPath.length() - 1) {
            throw new IllegalArgumentException("Source URL has no post slug: " + sourceUrl);
        }
        return trimmedPath.substring(lastSlash + 1);
    }

    private Timestamp timestamp(java.time.Instant value) {
        return value == null ? null : Timestamp.from(value);
    }
}
