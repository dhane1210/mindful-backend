package com.project.mindful.config;

import com.project.mindful.accounts.DemoAccounts;
import com.project.mindful.assessments.DemoAssessments;
import com.project.mindful.community.DemoCommunity;
import com.project.mindful.scheduling.DemoScheduling;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
final class DemoFixtures {
    private final DemoAssessments assessments;
    private final DemoAccounts accounts;
    private final DemoScheduling scheduling;
    private final DemoCommunity community;

    DemoFixtures(DemoAssessments assessments, DemoAccounts accounts, DemoScheduling scheduling, DemoCommunity community) {
        this.assessments = assessments;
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

        Long clinicId = scheduling.seedClinic();

        Long communityId = community.seedDiscussion(ids.rowan(), ids.mira(), ids.doctor());
        scheduling.seedAppointments(clinicId, ids.doctor(), ids.rowan());
        assessments.seedResult(ids.rowan(), 4);
        assessments.seedResult(ids.mira(), 6);

        community.seedChatAndMeeting(communityId, ids.rowan(), ids.mira());
    }
}
