package com.edusynapse.dto;

import com.edusynapse.entity.AssessmentType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class AssessmentDto {
    private AssessmentDto() {}
    /** courseId is optional: if omitted, the student's current active course is used. */
    public record Request(
        @NotNull(message = "Student is required") Long studentId,
        Long courseId,
        @NotBlank(message = "Title is required") @Size(max = 150) String title,
        @NotNull(message = "Type is required") AssessmentType assessmentType,
        @NotNull(message = "Maximum score is required") @DecimalMin(value = "0.01", message = "Maximum score must be greater than 0") @Digits(integer = 4, fraction = 2) BigDecimal maxScore,
        @NotNull(message = "Score is required") @DecimalMin(value = "0", message = "Score cannot be negative") @Digits(integer = 4, fraction = 2) BigDecimal score,
        @NotNull(message = "Date is required") @PastOrPresent(message = "Date cannot be in the future") LocalDate assessedOn) {}
    public record Response(Long id, Long studentId, String studentName, String enrollmentNo, Long branchId, String branchName,
                           Long courseId, String courseName, String title, AssessmentType assessmentType, BigDecimal maxScore,
                           BigDecimal score, double percentage, LocalDate assessedOn) {}
}
