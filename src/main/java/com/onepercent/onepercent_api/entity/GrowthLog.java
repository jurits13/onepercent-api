package com.onepercent.onepercent_api.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "growth_logs", uniqueConstraints = {@UniqueConstraint(columnNames = {"user_id", "date"})})
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class GrowthLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private LocalDate date;

    @Column(length = 400)
    private String rawText;

    private Boolean improvedToday;

    @ManyToMany
    @JoinTable(
            name = "growth_log_categories",
            joinColumns = @JoinColumn(name = "growth_log_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private List<Category> categories;

    private Instant createdAt;

    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

}
