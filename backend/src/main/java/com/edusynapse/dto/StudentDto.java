package com.edusynapse.dto;

import com.edusynapse.entity.StudentStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class StudentDto {
    private StudentDto() {}
    public record Request(
        @NotBlank(message = "Enrollment number is required") @Size(max = 30) String enrollmentNo,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
        @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Enter a valid phone number") String phone,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        @Size(max = 10) String gender,
        @Size(max = 255) String address,
        @Size(max = 100) String guardianName,
        @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Enter a valid phone number") String guardianPhone,
        @Email(message = "Enter a valid guardian email") @Size(max = 150) String guardianEmail,
        @NotNull(message = "Branch is required") Long branchId,
        Long courseId,
        LocalDate admissionDate,
        @NotNull(message = "Status is required") StudentStatus status) {}
    public record Response(Long id, String enrollmentNo, String name, String email, String phone, LocalDate dateOfBirth,
                           String gender, String address, String guardianName, String guardianPhone, String guardianEmail, Long branchId,
                           String branchName, Long courseId, String courseName, LocalDate admissionDate, StudentStatus status) {}
}
