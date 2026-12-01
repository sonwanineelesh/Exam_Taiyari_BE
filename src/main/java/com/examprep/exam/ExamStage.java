package com.examprep.exam;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam_stage")
public class ExamStage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "exam_id")
    private Exam exam;
    @Column(nullable = false) private String name;
    private short stageOrder = 1;
    private Integer durationMin;
    private BigDecimal totalMarks;
    @Column(nullable = false) private BigDecimal negativeMarking = BigDecimal.ZERO;

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sectionOrder ASC")
    private List<ExamSection> sections = new ArrayList<>();

    public Long getId() { return id; }
    @JsonIgnore
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public short getStageOrder() { return stageOrder; }
    public void setStageOrder(short o) { this.stageOrder = o; }
    public Integer getDurationMin() { return durationMin; }
    public void setDurationMin(Integer d) { this.durationMin = d; }
    public BigDecimal getTotalMarks() { return totalMarks; }
    public void setTotalMarks(BigDecimal m) { this.totalMarks = m; }
    public BigDecimal getNegativeMarking() { return negativeMarking; }
    public void setNegativeMarking(BigDecimal n) { this.negativeMarking = n; }
    public List<ExamSection> getSections() { return sections; }
}
