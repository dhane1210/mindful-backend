package com.project.mindful.models;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingAttendeeKey implements Serializable {
    private Long meetingId;
    private Long userId;
}