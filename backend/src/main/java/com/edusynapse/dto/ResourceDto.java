package com.edusynapse.dto;

import com.edusynapse.entity.ResourceStatus;
import com.edusynapse.entity.ResourceType;
import jakarta.validation.constraints.*;

public final class ResourceDto {
    private ResourceDto() {}
    public record Request(
        @NotNull(message = "Branch is required") Long branchId,
        @NotNull(message = "Type is required") ResourceType resourceType,
        @NotBlank(message = "Name is required") @Size(max = 120) String name,
        @NotNull(message = "Quantity is required") @Min(value = 0, message = "Quantity cannot be negative") @Max(100000) Integer quantity,
        @NotNull(message = "Available quantity is required") @Min(value = 0, message = "Available quantity cannot be negative") @Max(100000) Integer availableQuantity,
        @NotNull(message = "Status is required") ResourceStatus status) {}
    public record Response(Long id, Long branchId, String branchName, ResourceType resourceType, String name, Integer quantity,
                           Integer availableQuantity, double utilizationPercent, ResourceStatus status) {}
}
