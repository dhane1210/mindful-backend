package com.project.mindful.community.internal.membership;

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