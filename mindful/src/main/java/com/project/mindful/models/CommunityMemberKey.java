package com.project.mindful.models;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommunityMemberKey implements Serializable {
    private Long communityId;
    private Long userId;
}