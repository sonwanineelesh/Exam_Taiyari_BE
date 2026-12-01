package com.examprep.exam;

public class ExamNotFoundException extends RuntimeException {
    public ExamNotFoundException(String slug) {
        super("Exam not found: " + slug);
    }
}
