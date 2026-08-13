package com.ensah.nlp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "annotation_records",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "example_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Annotation {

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Category category;

    @Column(nullable = false, updatable = false)
    private LocalDateTime annotatedAt;

    @Column
    private Long durationSeconds;

    @PrePersist
    protected void onCreate() {
        annotatedAt = LocalDateTime.now();
    }
}
