package com.railconnectai.recommendations;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "ai_recommendations")
public class AiRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "source_code", nullable = false, length = 12)
    private String sourceCode;

    @Column(name = "destination_code", nullable = false, length = 12)
    private String destinationCode;

    @Column(name = "journey_date", nullable = false)
    private LocalDate journeyDate;

    @Column(name = "preferred_class", length = 20)
    private String preferredClass;

    @Column(name = "hard_arrival_deadline")
    private LocalTime hardArrivalDeadline;

    @Column(name = "max_budget", precision = 10, scale = 2)
    private BigDecimal maxBudget;

    @Column(name = "recommended_train_number", length = 16)
    private String recommendedTrainNumber;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AiRecommendation() {
    }

    public AiRecommendation(Long userId, String sourceCode, String destinationCode, LocalDate journeyDate,
                            String preferredClass, LocalTime hardArrivalDeadline, BigDecimal maxBudget,
                            String recommendedTrainNumber, String category, String explanation, boolean demo) {
        this.userId = userId;
        this.sourceCode = sourceCode;
        this.destinationCode = destinationCode;
        this.journeyDate = journeyDate;
        this.preferredClass = preferredClass;
        this.hardArrivalDeadline = hardArrivalDeadline;
        this.maxBudget = maxBudget;
        this.recommendedTrainNumber = recommendedTrainNumber;
        this.category = category;
        this.explanation = explanation;
        this.demo = demo;
    }

    public Long getId() {
        return id;
    }

    public String getRecommendedTrainNumber() {
        return recommendedTrainNumber;
    }

    public String getCategory() {
        return category;
    }

    public String getExplanation() {
        return explanation;
    }
}
