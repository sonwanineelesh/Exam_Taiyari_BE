package com.examprep.scraper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Service
public class ScrapedPostQueryService {
    private static final String LATEST_POSTS_SQL = """
        SELECT p.id, p.slug, p.title, p.source_url, p.published_at,
               COALESCE(string_agg(c.category_name, ', ' ORDER BY c.category_name), '') AS categories
        FROM scraped_post p
        LEFT JOIN scraped_post_category c ON c.post_id = p.id
        WHERE EXISTS (
            SELECT 1
            FROM scraped_post_category latest_job
            WHERE latest_job.post_id = p.id
              AND lower(btrim(latest_job.category_name)) = 'latest job'
        )
          AND EXISTS (
            SELECT 1
            FROM scraped_post_category sarkari_job
            WHERE sarkari_job.post_id = p.id
              AND lower(btrim(sarkari_job.category_name)) = 'sarkari job'
        )
          AND NOT EXISTS (
            SELECT 1
            FROM scraped_post_category admission
            WHERE admission.post_id = p.id
              AND lower(btrim(admission.category_name)) = 'admission'
        )
        GROUP BY p.id
        ORDER BY p.published_at DESC NULLS LAST, p.scraped_at DESC
        LIMIT 60
        """;

    private static final String POST_BY_SLUG_SQL = """
        SELECT p.id, p.slug, p.title, p.published_at,
               COALESCE(string_agg(c.category_name, ', ' ORDER BY c.category_name), '') AS categories
        FROM scraped_post p
        LEFT JOIN scraped_post_category c ON c.post_id = p.id
        WHERE p.slug = ?
        GROUP BY p.id
        ORDER BY p.published_at DESC NULLS LAST, p.scraped_at DESC
        LIMIT 1
        """;

    private static final String POST_FACTS_SQL = """
        SELECT section_title, fact_label, fact_value
        FROM scraped_post_fact
        WHERE post_id = ?
        ORDER BY fact_order
        """;

    private final JdbcTemplate jdbcTemplate;

    public ScrapedPostQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ScrapedPostResponse> findLatest() {
        return jdbcTemplate.query(LATEST_POSTS_SQL, (resultSet, rowNumber) -> {
            Timestamp publishedAt = resultSet.getTimestamp("published_at");
            return new ScrapedPostResponse(
                resultSet.getLong("id"),
                resultSet.getString("slug"),
                resultSet.getString("title"),
                resultSet.getString("source_url"),
                publishedAt == null ? null : publishedAt.toInstant(),
                resultSet.getString("categories")
            );
        });
    }

    public Optional<ScrapedPostDetailResponse> findBySlug(String slug) {
        List<ScrapedPostDetailResponse> posts = jdbcTemplate.query(
            POST_BY_SLUG_SQL,
            (resultSet, rowNumber) -> {
                Timestamp publishedAt = resultSet.getTimestamp("published_at");
                return new ScrapedPostDetailResponse(
                    resultSet.getLong("id"),
                    resultSet.getString("slug"),
                    resultSet.getString("title"),
                    publishedAt == null ? null : publishedAt.toInstant(),
                    resultSet.getString("categories"),
                    List.of()
                );
            },
            slug
        );
        if (posts.isEmpty()) {
            return Optional.empty();
        }

        ScrapedPostDetailResponse post = posts.get(0);
        List<ScrapedPostDetailResponse.Fact> facts = jdbcTemplate.query(
            POST_FACTS_SQL,
            (resultSet, rowNumber) -> new ScrapedPostDetailResponse.Fact(
                resultSet.getString("section_title"),
                resultSet.getString("fact_label"),
                resultSet.getString("fact_value")
            ),
            post.id()
        );
        return Optional.of(new ScrapedPostDetailResponse(
            post.id(),
            post.slug(),
            post.title(),
            post.publishedAt(),
            post.categories(),
            facts
        ));
    }
}
