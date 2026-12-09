package com.examprep.scraper;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.examprep.scraper.SarkariResultPageParser.Fact;

final class OfficialNotificationParser {
    private static final int MAX_PAGES = 50;
    private static final int MAX_FACT_LENGTH = 2_000;
    private static final int MAX_FACTS = 150;
    private static final int MAX_SYLLABUS_FACTS = 100;
    private static final Pattern RELEVANT_DETAIL = Pattern.compile(
        "\\b(important dates?|date of notification|date of examination|last date|date of commencement|vacanc\\w*|age limit|age relaxation|minimum age|maximum age|educational qualification|qualification|eligibility|pay scale|salary|application fee|examination fee|fee|scheme of examination|syllabus|selection process|number of posts|number of vacancies|physical standards?|height|nationality|reservation)\\b",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern NOTIFICATION_DATE = Pattern.compile(
        "(?i)^date of notification of examination\\s*[:\\-]?\\s*(.+)$"
    );
    private static final Pattern APPLICATION_DEADLINE = Pattern.compile(
        "(?i)^last date for filling up of application\\s*[:\\-]?\\s*(.+)$"
    );
    private static final Pattern EXAMINATION_DATE = Pattern.compile(
        "(?i)^date of examination\\s*[:\\-]?\\s*(.+)$"
    );
    private static final List<DateFactPattern> DATE_FACT_PATTERNS = List.of(
        new DateFactPattern(NOTIFICATION_DATE, "Date of notification"),
        new DateFactPattern(APPLICATION_DEADLINE, "Last date to apply"),
        new DateFactPattern(EXAMINATION_DATE, "Date of examination")
    );
    private static final Pattern NUMBERED_HEADING = Pattern.compile("^\\d+(?:\\.\\d+)*\\.?\\s+.+$");
    private static final Pattern CODE_SUBJECT_HEADING = Pattern.compile(
        "^[A-Z][A-Z\\s&()\\-]*(?:\\(Code No\\.\\s*\\d+\\))$"
    );
    private static final Pattern SYLLABUS_END_HEADING = Pattern.compile(
        "(?i)^(APPENDIX|ANNEX(?:URE)?|PART\\s+[A-Z]|INTELLIGENCE AND PERSONALITY TEST)\\b.*"
    );

    List<Fact> parse(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setEndPage(Math.min(document.getNumberOfPages(), MAX_PAGES));
            List<String> lines = Arrays.asList(stripper.getText(document).split("\\R", -1));
            int syllabusStart = findSyllabusStart(lines);
            int syllabusEnd = findSyllabusEnd(lines, syllabusStart);
            List<Fact> facts = new ArrayList<>(factsFromText(lines, syllabusStart, syllabusEnd));
            facts.addAll(syllabusFacts(lines, syllabusStart, syllabusEnd, facts.size()));
            return List.copyOf(facts);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Could not read the official notification PDF", exception);
        }
    }

    private List<Fact> factsFromText(List<String> lines, int syllabusStart, int syllabusEnd) {
        List<Fact> facts = new ArrayList<>();
        String sectionTitle = "Official Notification";
        int order = 0;

        for (int lineNumber = 0; lineNumber < lines.size(); lineNumber++) {
            if (lineNumber >= syllabusStart && lineNumber < syllabusEnd) {
                continue;
            }
            if (facts.size() >= MAX_FACTS) {
                break;
            }
            String line = normalize(lines.get(lineNumber));
            if (line.isEmpty()) {
                continue;
            }
            if (isHeading(line)) {
                sectionTitle = line.length() > 250 ? line.substring(0, 250) : line;
                continue;
            }
            if (!RELEVANT_DETAIL.matcher(line).find() || !hasExplicitValue(line)) {
                continue;
            }

            Fact fact = toFact(sectionTitle, line, order);
            String value = fact.value();
            if (!value.isEmpty()) {
                facts.add(new Fact(fact.sectionTitle(), fact.label(),
                    value.length() > MAX_FACT_LENGTH ? value.substring(0, MAX_FACT_LENGTH) : value,
                    order++));
            }
        }
        return List.copyOf(facts);
    }

    private List<Fact> syllabusFacts(List<String> lines, int start, int end, int order) {
        if (start < 0) {
            return List.of();
        }

        List<Fact> facts = new ArrayList<>();
        String subject = "Syllabus";
        String topic = "Syllabus detail";
        StringBuilder paragraph = new StringBuilder();

        for (int lineNumber = start + 1; lineNumber < end; lineNumber++) {
            String line = normalize(lines.get(lineNumber));
            if (line.isEmpty()) {
                order = addSyllabusFact(facts, paragraph, subject, topic, order);
                continue;
            }
            if (isSubjectHeading(line)) {
                order = addSyllabusFact(facts, paragraph, subject, topic, order);
                subject = line;
                topic = "Syllabus detail";
            } else if (isSyllabusSubheading(line)) {
                order = addSyllabusFact(facts, paragraph, subject, topic, order);
                topic = line;
            } else if (!line.matches("\\d{1,3}")) {
                if (!paragraph.isEmpty()) {
                    paragraph.append(' ');
                }
                paragraph.append(line);
            }
            if (facts.size() >= MAX_SYLLABUS_FACTS) {
                break;
            }
        }
        addSyllabusFact(facts, paragraph, subject, topic, order);
        return List.copyOf(facts);
    }

    private int addSyllabusFact(
        List<Fact> facts,
        StringBuilder paragraph,
        String subject,
        String topic,
        int order
    ) {
        String value = paragraph.toString().strip();
        paragraph.setLength(0);
        if (value.isEmpty() || facts.size() >= MAX_SYLLABUS_FACTS) {
            return order;
        }
        facts.add(new Fact(
            "Syllabus - " + subject,
            topic,
            value.length() > MAX_FACT_LENGTH ? value.substring(0, MAX_FACT_LENGTH) : value,
            order
        ));
        return order + 1;
    }

    private int findSyllabusStart(List<String> lines) {
        for (int lineNumber = lines.size() - 1; lineNumber >= 0; lineNumber--) {
            if ("SYLLABUS".equalsIgnoreCase(normalize(lines.get(lineNumber)))) {
                return lineNumber;
            }
        }
        return -1;
    }

    private int findSyllabusEnd(List<String> lines, int start) {
        if (start < 0) {
            return -1;
        }
        for (int lineNumber = start + 1; lineNumber < lines.size(); lineNumber++) {
            if (SYLLABUS_END_HEADING.matcher(normalize(lines.get(lineNumber))).matches()) {
                return lineNumber;
            }
        }
        return lines.size();
    }

    private String normalize(String line) {
        return line.replaceAll("\\s+", " ").strip();
    }

    private boolean isSubjectHeading(String line) {
        return CODE_SUBJECT_HEADING.matcher(line).matches();
    }

    private boolean isSyllabusSubheading(String line) {
        return line.length() <= 60 && !line.matches("\\d{1,3}") && isUppercaseHeading(line);
    }

    private boolean hasExplicitValue(String line) {
        int separator = line.indexOf(':');
        if (separator > 0 && separator < line.length() - 1) {
            return !line.substring(separator + 1).isBlank();
        }
        return line.chars().anyMatch(Character::isDigit);
    }

    private Fact toFact(String sectionTitle, String line, int order) {
        for (DateFactPattern datePattern : DATE_FACT_PATTERNS) {
            var matcher = datePattern.pattern().matcher(line);
            if (matcher.matches()) {
                return new Fact(sectionTitle, datePattern.label(), matcher.group(1).strip(), order);
            }
        }

        int separator = line.indexOf(':');
        if (separator > 0 && separator < 100) {
            return new Fact(sectionTitle, line.substring(0, separator).strip(),
                line.substring(separator + 1).strip(), order);
        }
        return new Fact(sectionTitle, "Official notification detail", line, order);
    }

    private boolean isHeading(String line) {
        if (line.length() > 120) {
            return false;
        }
        if (NUMBERED_HEADING.matcher(line).matches()) {
            String headingText = line.replaceFirst("^\\d+(?:\\.\\d+)*\\.?\\s+", "");
            if (isUppercaseHeading(headingText)) {
                return true;
            }
        }
        if (RELEVANT_DETAIL.matcher(line).find()) {
            return false;
        }
        return isUppercaseHeading(line);
    }

    private boolean isUppercaseHeading(String line) {
        String letters = line.replaceAll("[^\\p{L}]", "");
        return !letters.isEmpty() && letters.equals(letters.toUpperCase(Locale.ROOT));
    }

    private record DateFactPattern(Pattern pattern, String label) {
    }
}
