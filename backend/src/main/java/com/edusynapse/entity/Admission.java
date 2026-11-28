package com.edusynapse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "admissions")
@Getter
@Setter
@NoArgsConstructor
public class Admission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "branch_id", nullable = false) private Branch branch;
    @ManyToOne(optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @Column(name = "applicant_name", nullable = false, length = 100) private String applicantName;
    @Column(length = 150) private String email;
    @Column(length = 20) private String phone;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private AdmissionStatus status = AdmissionStatus.APPLIED;
    @Column(name = "applied_on", nullable = false) private LocalDate appliedOn;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}
