package com.edusynapse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "resources")
@Getter
@Setter
@NoArgsConstructor
public class Resource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "branch_id", nullable = false) private Branch branch;
    @Enumerated(EnumType.STRING) @Column(name = "resource_type", nullable = false, length = 40) private ResourceType resourceType;
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable = false) private Integer quantity = 0;
    @Column(name = "available_quantity", nullable = false) private Integer availableQuantity = 0;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ResourceStatus status = ResourceStatus.AVAILABLE;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}
