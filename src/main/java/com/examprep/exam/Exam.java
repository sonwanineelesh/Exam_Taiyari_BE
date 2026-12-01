package com.examprep.exam;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam")
public class Exam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true) private String slug;
    @Column(nullable = false) private String name;
    private String conductingBody;
    private String category;
    @Column(columnDefinition = "text") private String description;
    private String officialUrl;
    private Short minAge;
    private Short maxAge;
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stageOrder ASC")
    private List<ExamStage> stages = new ArrayList<>();

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getConductingBody() { return conductingBody; }
    public void setConductingBody(String v) { this.conductingBody = v; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public String getOfficialUrl() { return officialUrl; }
    public void setOfficialUrl(String u) { this.officialUrl = u; }
    public Short getMinAge() { return minAge; }
    public void setMinAge(Short v) { this.minAge = v; }
    public Short getMaxAge() { return maxAge; }
    public void setMaxAge(Short v) { this.maxAge = v; }
    public List<ExamStage> getStages() { return stages; }
}
