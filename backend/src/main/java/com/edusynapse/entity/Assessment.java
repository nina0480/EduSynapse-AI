package com.edusynapse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "assessments")
@Getter
@Setter
@NoArgsConstructor
public class Assessment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) private Student student;
    @ManyToOne(optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @Column(nullable = false, length = 150) private String title;
    @Enumerated(EnumType.STRING) @Column(name = "assessment_type", nullable = false, length = 30) private AssessmentType assessmentType;
    @Column(name = "max_score", nullable = false, precision = 6, scale = 2) private BigDecimal maxScore;
    @Column(precision = 6, scale = 2) private BigDecimal score;
    @Column(name = "assessed_on") private LocalDate assessedOn;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}
