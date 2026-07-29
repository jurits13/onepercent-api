package com.onepercent.onepercent_api.repository;

import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class GrowthLogRepositoryTest {

    @Autowired
    private GrowthLogRepository growthLogRepository;

    @Autowired
    private UserRepository userRepository;


    private User user;
    private LocalDate today;


    @BeforeEach
    void setUp() {

        today = LocalDate.now();

        user = new User();
        user.setEmail("juri@example.com");
        user.setUsername("juri");
        user.setPasswordHash("hash");
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
    }

    @Test
    void existsByUserAndDate_returnsTrueWhenLogExists() {

        GrowthLog log = new GrowthLog();
        log.setUser(user);
        log.setDate(today);
        log.setRawText("test entry");
        log.setImprovedToday(true);
        log.setCategories(List.of());
        growthLogRepository.save(log);

        boolean exists = growthLogRepository.existsByUserAndDate(user, today);

        assertThat(exists).isTrue();
    }

    @Test
    void existsByUserAndDate_returnsFalseWhenLogDoesntExists() {

        GrowthLog log = new GrowthLog();
        log.setUser(user);
        log.setDate(today.minusDays(1));
        log.setRawText("test entry");
        log.setImprovedToday(true);
        log.setCategories(List.of());
        growthLogRepository.save(log);

        boolean exists = growthLogRepository.existsByUserAndDate(user, today);

        assertThat(exists).isFalse();
    }

    @Test
    void findByUserAndDate_returnsCorrectLog() {

        GrowthLog log = new GrowthLog();
        log.setUser(user);
        log.setDate(today);
        log.setRawText("test entry");
        log.setImprovedToday(true);
        log.setCategories(List.of());
        growthLogRepository.save(log);

        Optional<GrowthLog> found = growthLogRepository.findByUserAndDate(user, today);

        assertThat(found).isPresent();
        assertThat(found.get().getRawText()).isEqualTo("test entry");
        assertThat(found.get().getDate()).isEqualTo(today);
    }

    @Test
    void findByUserOrderByDateDesc_returnsLogsInCorrectOrder() {

        // save an older log first
        GrowthLog olderLog = new GrowthLog();
        olderLog.setUser(user);
        olderLog.setDate(today.minusDays(2));
        olderLog.setRawText("older entry");
        olderLog.setImprovedToday(true);
        olderLog.setCategories(List.of());
        growthLogRepository.save(olderLog);

        // save a newer log second
        GrowthLog newerLog = new GrowthLog();
        newerLog.setUser(user);
        newerLog.setDate(today);
        newerLog.setRawText("newer entry");
        newerLog.setImprovedToday(true);
        newerLog.setCategories(List.of());
        growthLogRepository.save(newerLog);

        // ACT
        List<GrowthLog> logs = growthLogRepository.findByUserOrderByDateDesc(user);

        // ASSERT
        assertThat(logs).hasSize(2);
        assertThat(logs.get(0).getDate()).isEqualTo(today); // newest first
        assertThat(logs.get(1).getDate()).isEqualTo(today.minusDays(2)); // oldest last
    }
}