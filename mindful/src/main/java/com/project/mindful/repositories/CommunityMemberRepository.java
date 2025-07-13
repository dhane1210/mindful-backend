package com.project.mindful.repositories;

import com.project.mindful.models.CommunityMember;
import com.project.mindful.models.CommunityMemberKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommunityMemberRepository extends JpaRepository<CommunityMember, CommunityMemberKey> {
    List<CommunityMember> findByCommunityId(Long communityId);
    List<CommunityMember> findByUserId(Long userId);
    boolean existsByCommunityIdAndUserId(Long communityId, Long userId);
    void deleteByCommunityIdAndUserId(Long communityId, Long userId);
}
