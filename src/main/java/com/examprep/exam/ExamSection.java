package com.examprep.exam;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "exam_section")
public class ExamSection {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "stage_id")
    private ExamStage stage;
    @Column(nullable = false) private String name;
    private short sectionOrder = 1;
    @Column(nullable = false) private int numQuestions;
    @Column(name = "marks_per_q", nullable = false) private BigDecimal marksPerQ;

    public Long getId() { return id; }
    @JsonIgnore
    public ExamStage getStage() { return stage; }
    public void setStage(ExamStage s) { this.stage = s; }
    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public short getSectionOrder() { return sectionOrder; }
    public void setSectionOrder(short o) { this.sectionOrder = o; }
    public int getNumQuestions() { return numQuestions; }
    public void setNumQuestions(int n) { this.numQuestions = n; }
    public BigDecimal getMarksPerQ() { return marksPerQ; }
    public void setMarksPerQ(BigDecimal m) { this.marksPerQ = m; }
}
