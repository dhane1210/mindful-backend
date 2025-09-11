// CommentRepository.java - Updated for nested comments
package com.project.mindful.repositories;

import com.project.mindful.models.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByPostIdAndParentCommentIsNull(Long postId); // Top-level comments only
    List<Comment> findByParentCommentId(Long parentCommentId); // Replies to a specific comment
    int countByPostId(Long postId);
    int countByParentCommentId(Long parentCommentId);

    @Query("SELECT c FROM Comment c WHERE c.post.id = :postId ORDER BY c.createdAt ASC")
    List<Comment> findAllByPostId(@Param("postId") Long postId);
}