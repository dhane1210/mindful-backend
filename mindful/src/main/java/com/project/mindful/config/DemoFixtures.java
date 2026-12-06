package com.project.mindful.config;










import com.project.mindful.accounts.DemoAccounts;
import com.project.mindful.community.DemoCommunity;
import com.project.mindful.scheduling.DemoScheduling;
import com.project.mindful.models.*;
import com.project.mindful.accounts.internal.models.User;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
final class DemoFixtures {
    private final EntityManager entities;
    private final DemoAccounts accounts;
    private final DemoScheduling scheduling;
    private final DemoCommunity community;

    DemoFixtures(EntityManager entities, DemoAccounts accounts, DemoScheduling scheduling, DemoCommunity community) {
        this.entities = entities;
        this.accounts = accounts;
        this.scheduling = scheduling;
        this.community = community;
    }

    void insertIfAbsent() {
        var seeded = accounts.insertIfAbsent(scheduling.existingClinicCount());
        if (seeded.isEmpty()) {
            return;
        }
        var ids = seeded.orElseThrow();
        User rowan = entities.getReference(User.class, ids.rowan());
        User mira = entities.getReference(User.class, ids.mira());

        Long clinicId = scheduling.seedClinic();

        Long communityId = community.seedDiscussion(ids.rowan(), ids.mira(), ids.doctor());
        scheduling.seedAppointments(clinicId, ids.doctor(), ids.rowan());
        insertAssessment(rowan, 4);
        insertAssessment(mira, 6);

        community.seedChatAndMeeting(communityId, ids.rowan(), ids.mira());
    }

    private void insertAssessment(User user, int score) {
        var result = new QuizResult();
        result.setUser(user);
        result.setScore(score);
        result.setSubmittedAt(Instant.now());
        entities.persist(result);
    }
}
