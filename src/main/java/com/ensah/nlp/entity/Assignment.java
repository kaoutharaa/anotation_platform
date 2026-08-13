package com.ensah.nlp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "assignment_records",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "example_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "example_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Example example;

    @Column(nullable = false)
    private boolean completed = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @Column
    private LocalDateTime completedAt;

    @Column
    private LocalDateTime deadline;

    @PrePersist
    protected void onCreate() {
        assignedAt = LocalDateTime.now();
    }
}
