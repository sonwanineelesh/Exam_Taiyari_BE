package com.examprep.practice;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.examprep.practice.PracticeService.*;

@RestController
public class PracticeController {
    private final PracticeService practiceService;

    public PracticeController(PracticeService practiceService) {
        this.practiceService = practiceService;
    }

    @GetMapping("/api/exams/{slug}/syllabus")
    public List<SyllabusNode> getSyllabus(@PathVariable String slug) {
        return practiceService.getSyllabus(slug);
    }

    @GetMapping("/api/exams/{slug}/papers")
    public List<PreviousPaper> getPapers(@PathVariable String slug) {
        return practiceService.getPapers(slug);
    }

    @GetMapping("/api/exams/{slug}/tests")
    public List<TestSummary> getTests(@PathVariable String slug) {
        return practiceService.getTests(slug);
    }

    @GetMapping("/api/tests/{testId}")
    public PracticeTest getTest(@PathVariable String testId) {
        return practiceService.getTest(testId);
    }

    @PostMapping("/api/tests/{testId}/attempts")
    public AttemptResult submitAttempt(
        @PathVariable String testId,
        @RequestBody SubmitAttemptRequest request
    ) {
        return practiceService.submitAttempt(testId, request);
    }
}
