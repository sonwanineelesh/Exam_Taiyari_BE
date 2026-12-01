package com.examprep.exam;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ExamService {
    private final ExamRepository examRepository;

    public ExamService(ExamRepository examRepository) {
        this.examRepository = examRepository;
    }

    public List<Exam> findAll() {
        List<Exam> exams = examRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
        exams.forEach(this::initializeSections);
        return exams;
    }

    public Exam findBySlug(String slug) {
        Exam exam = examRepository.findBySlug(slug)
            .orElseThrow(() -> new ExamNotFoundException(slug));
        initializeSections(exam);
        return exam;
    }

    private void initializeSections(Exam exam) {
        exam.getStages().forEach(stage -> stage.getSections().size());
    }
}
