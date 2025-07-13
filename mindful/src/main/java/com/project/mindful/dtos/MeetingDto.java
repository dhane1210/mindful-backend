package com.project.mindful.dtos;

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
    private Instant startTime;
    private Instant endTime;
    private String videoJoinUrl;
}
