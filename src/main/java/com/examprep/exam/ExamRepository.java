package com.examprep.exam;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    @Override
    @EntityGraph(attributePaths = "stages")
    List<Exam> findAll(Sort sort);

    @EntityGraph(attributePaths = "stages")
    Optional<Exam> findBySlug(String slug);
}
