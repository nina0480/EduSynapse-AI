package com.edusynapse.dto;

import com.edusynapse.entity.CourseLevel;
import com.edusynapse.entity.Status;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class CourseDto {
    private CourseDto() {}
    public record Request(
        @NotBlank(message = "Course code is required") @Size(max = 20) String code,
        @NotBlank(message = "Course name is required") @Size(max = 150) String name,
        @Size(max = 2000) String description,
        @NotNull(message = "Duration is required") @Min(value = 1, message = "Duration must be at least 1 month") @Max(120) Integer durationMonths,
        @NotNull(message = "Fee is required") @DecimalMin(value = "0.0", message = "Fee cannot be negative") @Digits(integer = 8, fraction = 2) BigDecimal fee,
        @NotNull(message = "Level is required") CourseLevel level,
        @NotNull(message = "Status is required") Status status) {}
    public record Response(Long id, String code, String name, String description, Integer durationMonths, BigDecimal fee,
                           CourseLevel level, Status status) {}
}
