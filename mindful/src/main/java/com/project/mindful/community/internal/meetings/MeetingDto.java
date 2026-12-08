package com.project.mindful.community.internal.meetings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingDto {
    private Long id;
    private Long communityId;
    private Long hostId;
    private String hostName;
    private String title;
    private String description;
    private Instant startTime;
    private Instant endTime;
    private String meetingId;
    private Instant createdAt;
    private Boolean isActive;
    private Integer attendeeCount;
}

