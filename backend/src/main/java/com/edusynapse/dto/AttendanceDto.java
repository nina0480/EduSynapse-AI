package com.edusynapse.dto;

import com.edusynapse.entity.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class AttendanceDto {
    private AttendanceDto() {}
    public record Entry(@NotNull(message = "Student is required") Long studentId,
                        @NotNull(message = "Status is required") AttendanceStatus status,
                        @Size(max = 255) String remarks) {}
    public record BulkRequest(@NotNull(message = "Date is required") LocalDate date,
                              @NotEmpty(message = "At least one record is required") List<@Valid Entry> records) {}
    public record Response(Long id, Long studentId, String studentName, String enrollmentNo, Long branchId,
                           String branchName, LocalDate date, AttendanceStatus status, String remarks) {}
    public record StudentSummary(Long studentId, String studentName, String enrollmentNo, String branchName,
                                 long total, long present, long late, long absent, long excused, double percentage) {}
    public record Summary(double overallPercentage, long totalRecords, List<StudentSummary> students) {}
}
