package com.edusynapse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor
public class Branch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20) private String code;
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable = false, length = 80) private String city;
    @Column(length = 80) private String state;
    @Column(length = 255) private String address;
    @Column(length = 20) private String phone;
    @Column(length = 150) private String email;
    @Column(name = "manager_name", length = 100) private String managerName;
    @Column(nullable = false) private Integer capacity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Status status = Status.ACTIVE;
    @Column(name = "established_on") private LocalDate establishedOn;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}
