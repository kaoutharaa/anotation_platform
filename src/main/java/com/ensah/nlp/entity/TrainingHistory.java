package com.ensah.nlp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "training_histories")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrainingHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Dataset dataset;

    @Column(nullable = false)
    private String scriptType; // TRAIN, TEST

    @Column(length = 2000)
    private String parameters;

    @Column
    private Double accuracy;

    @Column
    private Double f1Score;

    @Column(columnDefinition = "TEXT")
    private String logs;

    @Column(columnDefinition = "TEXT")
    private String confusionMatrix;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @Column
    private LocalDateTime finishedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "launched_by_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User launchedBy;

    @PrePersist
    protected void onCreate() {
        startedAt = LocalDateTime.now();
    }

    public enum Status {
        RUNNING, COMPLETED, FAILED
    }
}
