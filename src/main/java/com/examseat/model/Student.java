package com.examseat.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "students")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reg_no", unique = true, nullable = false, length = 50)
    private String regNo;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "sin_no", unique = true, nullable = false, length = 30)
    private String sinNo;

    @Column(length = 20)
    private String gender;

    @Column(nullable = false)
    private Integer year;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "dept_code", referencedColumnName = "code")
    private Department department;

    @Column(name = "arrear_years", length = 50)
    private String arrearYears = "";

    @Column(name = "created_at", insertable = false, updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;
}
