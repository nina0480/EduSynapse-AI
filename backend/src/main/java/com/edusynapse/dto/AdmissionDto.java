package com.edusynapse.dto;

import com.edusynapse.entity.AdmissionStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class AdmissionDto {
    private AdmissionDto() {}
    public record Request(
        @NotNull(message = "Branch is required") Long branchId,
        @NotNull(message = "Course is required") Long courseId,
        @NotBlank(message = "Applicant name is required") @Size(max = 100) String applicantName,
        @Email(message = "Enter a valid email") @Size(max = 150) String email,
        @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Enter a valid phone number") String phone,
        @NotNull(message = "Status is required") AdmissionStatus status,
        @NotNull(message = "Application date is required") @PastOrPresent(message = "Date cannot be in the future") LocalDate appliedOn) {}
    public record Response(Long id, Long branchId, String branchName, Long courseId, String courseName, String applicantName,
                           String email, String phone, AdmissionStatus status, LocalDate appliedOn) {}
}
