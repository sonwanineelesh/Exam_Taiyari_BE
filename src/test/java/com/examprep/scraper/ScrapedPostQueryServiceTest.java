package com.examprep.scraper;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScrapedPostQueryServiceTest {
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final ScrapedPostQueryService queryService = new ScrapedPostQueryService(jdbcTemplate);

    @Test
    void latestUpdatesQueryIncludesOnlyLatestGovernmentJobPosts() {
        when(jdbcTemplate.query(anyString(),
            org.mockito.ArgumentMatchers.<RowMapper<ScrapedPostResponse>>any()))
            .thenReturn(List.of(new ScrapedPostResponse(
                1L,
                "ccl-apprentice-2026",
                "CCL Central Coalfields Apprentice Online Form 2026",
                "https://sarkariresult.com.cm/ccl-apprentice-2026/",
                Instant.parse("2026-12-03T11:15:26Z"),
                "Latest Job, Sarkari Job"
            )));

        assertThat(queryService.findLatest()).hasSize(1);

        ArgumentCaptor<String> query = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(
            query.capture(),
            org.mockito.ArgumentMatchers.<RowMapper<ScrapedPostResponse>>any()
        );
        assertThat(query.getValue())
            .contains("= 'latest job'")
            .contains("= 'sarkari job'")
            .contains("= 'admission'");
    }

    @Test
    void findsScrapedExamDetailsAndFactsBySlug() {
        when(jdbcTemplate.query(
            anyString(),
            org.mockito.ArgumentMatchers.<RowMapper<ScrapedPostDetailResponse>>any(),
            eq("uksssc-group-c-scaler-2026")
        )).thenReturn(List.of(new ScrapedPostDetailResponse(
            12L,
            "uksssc-group-c-scaler-2026",
            "UKSSSC Group C Scaler Admit Card 2026",
            Instant.parse("2026-12-02T12:00:00Z"),
            "Admit Card",
            List.of()
        )));
        when(jdbcTemplate.query(
            anyString(),
            org.mockito.ArgumentMatchers.<RowMapper<ScrapedPostDetailResponse.Fact>>any(),
            eq(12L)
        )).thenReturn(List.of(new ScrapedPostDetailResponse.Fact(
            "Important Dates",
            "Exam Date",
            "December 2026"
        )));

        var result = queryService.findBySlug("uksssc-group-c-scaler-2026");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().facts()).containsExactly(
            new ScrapedPostDetailResponse.Fact("Important Dates", "Exam Date", "December 2026")
        );
    }

    @Test
    void returnsEmptyWhenSlugDoesNotMatchAScrapedPost() {
        when(jdbcTemplate.query(
            anyString(),
            org.mockito.ArgumentMatchers.<RowMapper<ScrapedPostDetailResponse>>any(),
            eq("missing")
        )).thenReturn(List.of());

        assertThat(queryService.findBySlug("missing")).isEmpty();
    }
}
