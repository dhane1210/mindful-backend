package com.project.mindful.community.internal.meetings;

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

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Builder.Default
    private Instant joinedAt = Instant.now();

    @Builder.Default
    private Instant leftAt = null;
}