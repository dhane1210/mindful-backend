package com.project.mindful.repositories;

import com.project.mindful.models.CommunityMember;
import com.project.mindful.models.CommunityMemberKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommunityMemberRepository extends JpaRepository<CommunityMember, CommunityMemberKey> {
    List<CommunityMember> findByCommunityId(Long communityId);
    List<CommunityMember> findByUserId(Long userId);
    boolean existsByCommunityIdAndUserId(Long communityId, Long userId);

    @Modifying
    @Query("DELETE FROM CommunityMember cm WHERE cm.id.communityId = :communityId AND cm.id.userId = :userId")
    void deleteByCommunityIdAndUserId(@Param("communityId") Long communityId, @Param("userId") Long userId);
}
