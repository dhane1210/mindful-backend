package com.project.mindful.models;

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

    @EmbeddedId
    private MeetingAttendeeKey id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("meetingId")
    @JoinColumn(name = "meeting_id")
    private Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private RsvpStatus rsvpStatus = RsvpStatus.MAYBE;

    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
}