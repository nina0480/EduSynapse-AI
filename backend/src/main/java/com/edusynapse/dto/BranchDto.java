package com.edusynapse.dto;

import com.edusynapse.entity.Status;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class BranchDto {
    private BranchDto() {}
    public record Request(
        @NotBlank(message = "Branch code is required") @Size(max = 20) String code,
        @NotBlank(message = "Branch name is required") @Size(max = 120) String name,
        @NotBlank(message = "City is required") @Size(max = 80) String city,
        @Size(max = 80) String state,
        @Size(max = 255) String address,
        @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Enter a valid phone number") String phone,
        @Email(message = "Enter a valid email") @Size(max = 150) String email,
        @Size(max = 100) String managerName,
        @NotNull(message = "Capacity is required") @Min(value = 1, message = "Capacity must be at least 1") @Max(100000) Integer capacity,
        @NotNull(message = "Status is required") Status status,
        LocalDate establishedOn) {}
    public record Response(Long id, String code, String name, String city, String state, String address, String phone,
                           String email, String managerName, Integer capacity, Status status, LocalDate establishedOn,
                           long studentCount, long facultyCount) {}
}
