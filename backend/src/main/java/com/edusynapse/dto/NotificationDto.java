package com.edusynapse.dto;

import com.edusynapse.entity.NotificationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class NotificationDto {
    private NotificationDto() {}
    public record Response(Long id, Long studentId, String studentName, String enrollmentNo, Long branchId, String branchName,
                           String guardianName, String recipient, LocalDate attendanceDate, NotificationStatus status,
                           String errorMessage, LocalDateTime sentAt, LocalDateTime createdAt) {}
}
