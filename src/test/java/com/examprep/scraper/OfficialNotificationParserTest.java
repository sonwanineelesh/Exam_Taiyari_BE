package com.examprep.scraper;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OfficialNotificationParserTest {
    private final OfficialNotificationParser parser = new OfficialNotificationParser();

    @Test
    void extractsRelevantFactsFromNotificationPdf() throws Exception {
        byte[] pdf = createPdf(
            "1. IMPORTANT DATES",
            "Date of Notification of Examination 02.12.2026",
            "Last date for filling up of Application 22.12.2026",
            "Date of Examination 11.04.2027",
            "Educational qualification: Graduate",
            "Applicants should satisfy the eligibility conditions.",
            "This unrelated paragraph is ignored."
        );

        List<SarkariResultPageParser.Fact> facts = parser.parse(pdf);

        assertThat(facts).containsExactly(
            new SarkariResultPageParser.Fact(
                "1. IMPORTANT DATES",
                "Date of notification",
                "02.12.2026",
                0
            ),
            new SarkariResultPageParser.Fact(
                "1. IMPORTANT DATES",
                "Last date to apply",
                "22.12.2026",
                1
            ),
            new SarkariResultPageParser.Fact(
                "1. IMPORTANT DATES",
                "Date of examination",
                "11.04.2027",
                2
            ),
            new SarkariResultPageParser.Fact(
                "1. IMPORTANT DATES",
                "Educational qualification",
                "Graduate",
                3
            )
        );
    }

    @Test
    void rejectsNonPdfContent() {
        assertThatThrownBy(() -> parser.parse("not a PDF".getBytes()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Could not read the official notification PDF");
    }

    private byte[] createPdf(String... lines) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(50, 750);
                for (String line : lines) {
                    content.showText(line);
                    content.newLineAtOffset(0, -20);
                }
                content.endText();
            }
            document.save(output);
            return output.toByteArray();
        }
    }
}
