package com.examprep.practice;

import com.examprep.exam.ExamService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class PracticeServiceTest {
    private final PracticeService practiceService = new PracticeService(mock(ExamService.class));

    @Test
    void testQuestionsDoNotExposeAnswersBeforeSubmission() throws Exception {
        PracticeService.PracticeTest test = practiceService.getTest("sample-quiz");
        String json = new ObjectMapper().writeValueAsString(test);

        assertThat(test.questions()).hasSize(10);
        assertThat(json).doesNotContain("correctIndex", "explanation");
    }

    @Test
    void submissionGradesCorrectAndSkippedAnswersOnTheServer() {
        PracticeService.AttemptResult result = practiceService.submitAttempt(
            "sample-quiz",
            new PracticeService.SubmitAttemptRequest(Map.of("1", 1), Map.of("1", 12))
        );

        assertThat(result.correct()).isEqualTo(1);
        assertThat(result.wrong()).isZero();
        assertThat(result.skipped()).isEqualTo(9);
        assertThat(result.score()).isEqualByComparingTo("2");
        assertThat(result.items().get(0).timeSpent()).isEqualTo(12);
    }

    @Test
    void submissionRejectsAnswersForOptionsThatDoNotExist() {
        assertThatThrownBy(() -> practiceService.submitAttempt(
            "quant-quiz",
            new PracticeService.SubmitAttemptRequest(Map.of("1", 99), Map.of())
        )).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
}
