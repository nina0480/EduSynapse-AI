package com.edusynapse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One row per (student, absent date): the log of the e-mail sent to the guardian. */
@Entity
@Table(name = "absence_notifications")
@Getter
@Setter
@NoArgsConstructor
public class AbsenceNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) private Student student;
    @Column(name = "attendance_date", nullable = false) private LocalDate attendanceDate;
    @Column(length = 150) private String recipient;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private NotificationStatus status;
    @Column(name = "error_message", length = 255) private String errorMessage;
    @Column(name = "sent_at") private LocalDateTime sentAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}
