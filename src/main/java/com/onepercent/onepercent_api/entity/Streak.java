package com.onepercent.onepercent_api.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "streaks")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Streak {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;


    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private int currentStreak;

    private int longestStreak;

    private LocalDate lastLogDate;

    private double multiplier;

    private int improvedDaysCount;

}
