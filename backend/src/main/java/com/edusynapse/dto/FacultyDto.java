package com.edusynapse.dto;

import com.edusynapse.entity.Status;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class FacultyDto {
    private FacultyDto() {}
    public record Request(
        @NotBlank(message = "Employee code is required") @Size(max = 20) String employeeCode,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
        @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Enter a valid phone number") String phone,
        @Size(max = 120) String specialization,
        @Size(max = 80) String designation,
        @NotNull(message = "Branch is required") Long branchId,
        LocalDate joinedOn,
        @NotNull(message = "Status is required") Status status) {}
    public record Response(Long id, String employeeCode, String name, String email, String phone, String specialization,
                           String designation, Long branchId, String branchName, LocalDate joinedOn, Status status) {}
}
