package com.examprep.exam;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamServiceTest {
    private final ExamRepository examRepository = mock(ExamRepository.class);
    private final ExamService examService = new ExamService(examRepository);

    @Test
    void findAllReturnsExamsSortedByName() {
        Exam exam = new Exam();
        exam.setName("SSC CHSL");
        when(examRepository.findAll(any(Sort.class))).thenReturn(List.of(exam));

        assertThat(examService.findAll()).containsExactly(exam);
        verify(examRepository).findAll(any(Sort.class));
    }

    @Test
    void findBySlugReturnsExam() {
        Exam exam = new Exam();
        exam.setSlug("ssc-chsl");
        when(examRepository.findBySlug("ssc-chsl")).thenReturn(Optional.of(exam));

        assertThat(examService.findBySlug("ssc-chsl")).isSameAs(exam);
    }

    @Test
    void findBySlugThrowsWhenExamDoesNotExist() {
        when(examRepository.findBySlug("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> examService.findBySlug("missing"))
            .isInstanceOf(ExamNotFoundException.class)
            .hasMessage("Exam not found: missing");
    }
}
