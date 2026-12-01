package com.examprep.practice;

import com.examprep.exam.ExamNotFoundException;
import com.examprep.exam.ExamService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PracticeService {
    private static final BigDecimal MARKS_PER_QUESTION = new BigDecimal("2");
    private static final BigDecimal NEGATIVE_MARKING = new BigDecimal("0.5");

    private static final List<Question> QUESTIONS = List.of(
        question(1, "Quantitative Aptitude", "Percentage", "What is 15% of 240?",
            List.of("30", "36", "40", "24"), 1, "240 × 15 / 100 = 36."),
        question(2, "Quantitative Aptitude", "Simple & Compound Interest",
            "What is the simple interest on ₹5,000 at 8% per annum for 3 years?",
            List.of("₹1,000", "₹1,200", "₹1,400", "₹1,600"), 1,
            "SI = P × R × T / 100 = 5000 × 8 × 3 / 100 = ₹1,200."),
        question(3, "Quantitative Aptitude", "Time, Speed & Distance",
            "A train runs at 60 km/h. How many metres does it cover in one minute?",
            List.of("600 m", "1,000 m", "1,200 m", "3,600 m"), 1,
            "60 km/h = 1 km/min = 1,000 m per minute."),
        question(4, "Quantitative Aptitude", "LCM & HCF", "What is the LCM of 12 and 18?",
            List.of("6", "24", "36", "72"), 2, "12 = 2²×3 and 18 = 2×3², so LCM = 2²×3² = 36."),
        question(5, "General Intelligence & Reasoning", "Number Series",
            "Find the next number: 2, 6, 12, 20, 30, ?", List.of("38", "40", "42", "44"), 2,
            "Differences are 4, 6, 8, 10, so the next is 30 + 12 = 42."),
        question(6, "General Intelligence & Reasoning", "Blood Relations",
            "Pointing to a man, a woman says, \"His mother is the only daughter of my mother.\" How is the woman related to the man?",
            List.of("Mother", "Sister", "Aunt", "Daughter"), 0,
            "The only daughter of the woman's mother is the woman herself, so she is the man's mother."),
        question(7, "English Comprehension", "Vocabulary", "Choose the synonym of BENEVOLENT.",
            List.of("Cruel", "Kind", "Lazy", "Angry"), 1, "Benevolent means well-meaning and kind."),
        question(8, "English Comprehension", "Grammar",
            "Fill in the blank: She has been living here ___ 2015.",
            List.of("for", "since", "from", "during"), 1,
            "\"Since\" is used with a point in time; \"for\" is used with a duration."),
        question(9, "General Awareness", "Polity",
            "Which Article of the Indian Constitution abolishes untouchability?",
            List.of("Article 14", "Article 15", "Article 17", "Article 21"), 2,
            "Article 17 abolishes untouchability and forbids its practice in any form."),
        question(10, "General Awareness", "Economy",
            "In which year was the Reserve Bank of India established?",
            List.of("1921", "1935", "1947", "1949"), 1,
            "The RBI was established on 1 April 1935 under the RBI Act, 1934.")
    );

    private static final List<TestDefinition> TESTS = List.of(
        new TestDefinition("sample-quiz", "Mixed practice quiz", 10, List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L)),
        new TestDefinition("quant-quiz", "Quantitative Aptitude quiz", 5, List.of(1L, 2L, 3L, 4L)),
        new TestDefinition("reasoning-quiz", "Reasoning quiz", 3, List.of(5L, 6L))
    );

    private final ExamService examService;

    public PracticeService(ExamService examService) {
        this.examService = examService;
    }

    public List<SyllabusNode> getSyllabus(String examSlug) {
        requireExam(examSlug);
        if (!"ssc-chsl".equals(examSlug)) {
            return List.of();
        }
        return List.of(
            node("Quantitative Aptitude", "Percentage", "Simple & Compound Interest", "Time, Speed & Distance", "LCM & HCF"),
            node("General Intelligence & Reasoning", "Number Series", "Blood Relations", "Coding-Decoding"),
            node("English Comprehension", "Vocabulary", "Grammar", "Reading Comprehension"),
            node("General Awareness", "Polity", "Economy", "Current Affairs")
        );
    }

    public List<PreviousPaper> getPapers(String examSlug) {
        requireExam(examSlug);
        return List.of();
    }

    public List<TestSummary> getTests(String examSlug) {
        requireExam(examSlug);
        if (!"ssc-chsl".equals(examSlug)) {
            return List.of();
        }
        return TESTS.stream()
            .map(test -> new TestSummary(test.id(), "QUIZ", test.title(), test.durationMin(), test.questionIds().size()))
            .toList();
    }

    public PracticeTest getTest(String testId) {
        TestDefinition test = findTest(testId);
        List<TestQuestion> questions = questionsFor(test).stream()
            .map(question -> new TestQuestion(
                question.id(),
                question.section(),
                question.topic(),
                question.text(),
                optionsFor(question)
            ))
            .toList();
        return new PracticeTest(
            test.id(),
            test.title(),
            test.durationMin(),
            MARKS_PER_QUESTION,
            NEGATIVE_MARKING,
            questions
        );
    }

    public AttemptResult submitAttempt(String testId, SubmitAttemptRequest request) {
        TestDefinition test = findTest(testId);
        Map<String, Integer> answers = request.answers() == null ? Map.of() : request.answers();
        Map<String, Integer> timeSpent = request.timeSpent() == null ? Map.of() : request.timeSpent();
        List<Question> questions = questionsFor(test);

        for (Map.Entry<String, Integer> answer : answers.entrySet()) {
            Question question = findQuestion(questions, answer.getKey());
            if (answer.getValue() == null || answer.getValue() < 0 || answer.getValue() >= question.options().size()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid option for question " + answer.getKey());
            }
        }
        for (Map.Entry<String, Integer> entry : timeSpent.entrySet()) {
            findQuestion(questions, entry.getKey());
            if (entry.getValue() == null || entry.getValue() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid time spent for question " + entry.getKey());
            }
        }

        int correct = 0;
        int wrong = 0;
        BigDecimal score = BigDecimal.ZERO;
        List<ReviewedAnswer> items = questions.stream().map(question -> {
            Integer pickedIndex = answers.get(Long.toString(question.id()));
            String status = pickedIndex == null ? "skipped"
                : pickedIndex == question.correctIndex() ? "correct" : "wrong";
            return new ReviewedAnswer(
                question.id(),
                question.section(),
                question.topic(),
                question.text(),
                question.options(),
                question.correctIndex(),
                pickedIndex,
                status,
                question.explanation(),
                timeSpent.getOrDefault(Long.toString(question.id()), 0)
            );
        }).toList();

        for (ReviewedAnswer item : items) {
            if ("correct".equals(item.status())) {
                correct++;
                score = score.add(MARKS_PER_QUESTION);
            } else if ("wrong".equals(item.status())) {
                wrong++;
                score = score.subtract(NEGATIVE_MARKING);
            }
        }

        return new AttemptResult(
            UUID.randomUUID().toString(),
            test.id(),
            test.title(),
            Instant.now().toString(),
            score,
            MARKS_PER_QUESTION.multiply(BigDecimal.valueOf(questions.size())),
            correct,
            wrong,
            questions.size() - correct - wrong,
            items
        );
    }

    private void requireExam(String slug) {
        try {
            examService.findBySlug(slug);
        } catch (ExamNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        }
    }

    private static TestDefinition findTest(String testId) {
        return TESTS.stream()
            .filter(test -> test.id().equals(testId))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test not found: " + testId));
    }

    private static List<Question> questionsFor(TestDefinition test) {
        return test.questionIds().stream()
            .map(id -> findQuestion(QUESTIONS, Long.toString(id)))
            .toList();
    }

    private static Question findQuestion(List<Question> questions, String id) {
        try {
            long questionId = Long.parseLong(id);
            return questions.stream()
                .filter(question -> question.id() == questionId)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Question is not part of this test: " + id));
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid question id: " + id, exception);
        }
    }

    private static List<Option> optionsFor(Question question) {
        return java.util.stream.IntStream.range(0, question.options().size())
            .mapToObj(index -> new Option(index, question.options().get(index)))
            .toList();
    }

    private static SyllabusNode node(String title, String... children) {
        return new SyllabusNode(title, java.util.Arrays.stream(children)
            .map(child -> new SyllabusNode(child, List.of()))
            .toList());
    }

    private static Question question(
        long id,
        String section,
        String topic,
        String text,
        List<String> options,
        int correctIndex,
        String explanation
    ) {
        return new Question(id, section, topic, text, options, correctIndex, explanation);
    }

    private record Question(
        long id,
        String section,
        String topic,
        String text,
        List<String> options,
        int correctIndex,
        String explanation
    ) {}

    private record TestDefinition(String id, String title, int durationMin, List<Long> questionIds) {}

    public record SyllabusNode(String title, List<SyllabusNode> children) {}
    public record PreviousPaper(long id, int year, String shift) {}
    public record TestSummary(String id, String type, String title, int durationMin, int questionCount) {}
    public record Option(int id, String text) {}
    public record TestQuestion(long id, String section, String topic, String text, List<Option> options) {}
    public record PracticeTest(
        String id,
        String title,
        int durationMin,
        BigDecimal marksPerQ,
        BigDecimal negativeMarking,
        List<TestQuestion> questions
    ) {}
    public record SubmitAttemptRequest(Map<String, Integer> answers, Map<String, Integer> timeSpent) {}
    public record ReviewedAnswer(
        long id,
        String section,
        String topic,
        String text,
        List<String> options,
        int correctIndex,
        Integer pickedIndex,
        String status,
        String explanation,
        int timeSpent
    ) {}
    public record AttemptResult(
        String attemptId,
        String testId,
        String title,
        String submittedAt,
        BigDecimal score,
        BigDecimal maxScore,
        int correct,
        int wrong,
        int skipped,
        List<ReviewedAnswer> items
    ) {}
}
