package com.ensah.nlp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "examples")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Example {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "example_text_values", joinColumns = @JoinColumn(name = "example_id"))
    @Column(name = "text", columnDefinition = "TEXT")
    private List<String> texts = new ArrayList<>();

    @Column
    private String externalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Dataset dataset;

    @Column(nullable = false)
    private int assignedCount = 0;

    public boolean isPair() {
        return texts != null && texts.size() > 1;
    }
}
