package com.examprep.scraper;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SarkariResultPageParserTest {
    private final SarkariResultPageParser parser = new SarkariResultPageParser();

    @Test
    void parsesFeedMetadataAndCategories() {
        String feed = """
            <rss><channel><item>
              <title>UPSC CDS-I Online Form 2027</title>
              <link>https://sarkariresult.com.cm/upsc-cds-i-2027/</link>
              <pubDate>Wed, 02 Dec 2026 12:57:57 +0000</pubDate>
              <category><![CDATA[Latest Job]]></category>
              <category><![CDATA[Sarkari Job]]></category>
            </item></channel></rss>
            """;

        List<SarkariResultPageParser.FeedPost> posts = parser.parseFeed(feed);

        assertThat(posts).containsExactly(new SarkariResultPageParser.FeedPost(
            "UPSC CDS-I Online Form 2027",
            "https://sarkariresult.com.cm/upsc-cds-i-2027/",
            Instant.parse("2026-12-02T12:57:57Z"),
            List.of("Latest Job", "Sarkari Job")
        ));
    }

    @Test
    void extractsFactsAndOfficialLinksWithoutSavingSiteOrSocialLinks() {
        String html = """
            <html>
              <head>
                <meta property="article:published_time" content="2026-12-02T18:27:57+05:30">
                <meta property="article:modified_time" content="2026-12-02T18:28:00+05:30">
              </head>
              <body>
                <article>
                  <h1 class="entry-title">UPSC CDS-I Online Form 2027</h1>
                  <div class="entry-content">
                    <h2>Important Dates</h2>
                    <ul><li>Online Apply Last Date: <strong>22 December 2026</strong></li></ul>
                    <h2>Vacancy Details</h2>
                    <table><tr><th>Post Name</th><th>No. Of Post</th></tr>
                      <tr><td>IMA</td><td>100</td></tr>
                    </table>
                    <a href="https://upsc.gov.in/whats-new">Official Website</a>
                    <a href="https://sarkariresult.com.cm/related/">Related post</a>
                    <a href="https://whatsapp.com/channel/example">WhatsApp</a>
                  </div>
                </article>
              </body>
            </html>
            """;

        SarkariResultPageParser.ScrapedPage page = parser.parsePage(Jsoup.parse(html));

        assertThat(page.title()).isEqualTo("UPSC CDS-I Online Form 2027");
        assertThat(page.publishedAt()).isEqualTo(Instant.parse("2026-12-02T12:57:57Z"));
        assertThat(page.modifiedAt()).isEqualTo(Instant.parse("2026-12-02T12:58:00Z"));
        assertThat(page.facts()).contains(
            new SarkariResultPageParser.Fact("Important Dates", "Online Apply Last Date", "22 December 2026", 0),
            new SarkariResultPageParser.Fact("Vacancy Details", "Post Name", "No. Of Post", 1),
            new SarkariResultPageParser.Fact("Vacancy Details", "IMA", "100", 2)
        );
        assertThat(page.links()).containsExactly(new SarkariResultPageParser.OutboundLink(
            "Official Website", "https://upsc.gov.in/whats-new", "OFFICIAL"
        ));
    }

    @Test
    void rejectsArticlePagesWithoutAnEntryContentRegion() {
        assertThatThrownBy(() -> parser.parsePage(Jsoup.parse("<h1>Title</h1>")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Article page has no entry content");
    }

    @Test
    void parsesArticleContentInsideGeneratePressMainRegion() {
        String html = """
            <main class="site-main">
              <div class="gb-container">
                <h1 class="gb-headline">UKSSSC Group C Scaler Admit Card 2026</h1>
                <h4>Important Dates</h4>
                <ul><li>Exam Date: December 2026</li></ul>
                <a href="https://sssc.uk.gov.in/">Official Website</a>
              </div>
            </main>
            """;

        SarkariResultPageParser.ScrapedPage page = parser.parsePage(Jsoup.parse(html));

        assertThat(page.title()).isEqualTo("UKSSSC Group C Scaler Admit Card 2026");
        assertThat(page.facts()).containsExactly(
            new SarkariResultPageParser.Fact("Important Dates", "Exam Date", "December 2026", 0)
        );
        assertThat(page.links()).containsExactly(new SarkariResultPageParser.OutboundLink(
            "Official Website", "https://sssc.uk.gov.in/", "OFFICIAL"
        ));
    }

    @Test
    void identifiesCheckOfficialNotificationPdfFromItsTableRow() {
        String html = """
            <main class="site-main">
              <h1>UPSC CDS-I Recruitment 2027</h1>
              <table>
                <tr>
                  <td>Check Official Notification</td>
                  <td><a href="http://sarkariresult.com.cm/wp-content/uploads/notice.pdf">Click Here</a></td>
                </tr>
              </table>
              <a href="https://upsc.gov.in/">UPSC Official Website</a>
            </main>
            """;

        SarkariResultPageParser.ScrapedPage page = parser.parsePage(Jsoup.parse(html));

        assertThat(page.links()).containsExactly(
            new SarkariResultPageParser.OutboundLink(
                "Check Official Notification",
                "http://sarkariresult.com.cm/wp-content/uploads/notice.pdf",
                "NOTIFICATION"
            ),
            new SarkariResultPageParser.OutboundLink(
                "UPSC Official Website",
                "https://upsc.gov.in/",
                "OFFICIAL"
            )
        );
        assertThat(page.facts()).isEmpty();
    }
}
