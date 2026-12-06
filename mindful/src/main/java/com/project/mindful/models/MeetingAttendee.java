package com.project.mindful.models;

import com.project.mindful.accounts.internal.models.User;

import com.project.mindful.enums.RsvpStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "meeting_attendees")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingAttendee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Builder.Default
    private Instant joinedAt = Instant.now();

    @Builder.Default
    private Instant leftAt = null;
}