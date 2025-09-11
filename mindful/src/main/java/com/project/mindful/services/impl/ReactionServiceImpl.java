// ReactionServiceImpl.java - New service implementation
package com.project.mindful.services.impl;

import com.project.mindful.dtos.ReactionDto;
import com.project.mindful.dtos.ReactionStatsDto;
import com.project.mindful.enums.ReactionType;
import com.project.mindful.models.Comment;
import com.project.mindful.models.Post;
import com.project.mindful.models.Reaction;
import com.project.mindful.models.User;
import com.project.mindful.repositories.CommentRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.repositories.ReactionRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.ReactionService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReactionServiceImpl implements ReactionService {

    private final ReactionRepository reactionRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public ReactionDto addReaction(ReactionDto dto) {
        // Check if user already reacted to this post/comment
        Optional<Reaction> existingReaction;
        if (dto.getPostId() != null) {
            existingReaction = reactionRepository.findByPostIdAndUserId(dto.getPostId(), dto.getUserId());
        } else if (dto.getCommentId() != null) {
            existingReaction = reactionRepository.findByCommentIdAndUserId(dto.getCommentId(), dto.getUserId());
        } else {
            throw new RuntimeException("Must specify either postId or commentId");
        }

        if (existingReaction.isPresent()) {
            // Update existing reaction
            Reaction reaction = existingReaction.get();
            reaction.setType(dto.getType());
            Reaction updated = reactionRepository.save(reaction);
            return convertToDto(updated);
        } else {
            // Create new reaction
            Reaction reaction = new Reaction();
            reaction.setType(dto.getType());

            User user = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            reaction.setUser(user);

            if (dto.getPostId() != null) {
                Post post = postRepository.findById(dto.getPostId())
                        .orElseThrow(() -> new RuntimeException("Post not found"));
                reaction.setPost(post);
            } else if (dto.getCommentId() != null) {
                Comment comment = commentRepository.findById(dto.getCommentId())
                        .orElseThrow(() -> new RuntimeException("Comment not found"));
                reaction.setComment(comment);
            }

            Reaction saved = reactionRepository.save(reaction);
            return convertToDto(saved);
        }
    }

    @Override
    @Transactional
    public void removeReaction(Long reactionId) {
        reactionRepository.deleteById(reactionId);
    }

    @Override
    @Transactional(readOnly = true)
    public ReactionStatsDto getReactionStatsForPost(Long postId, Long userId) {
        List<Object[]> reactionCounts = reactionRepository.countReactionsByTypeForPost(postId);
        Map<String, Integer> countsMap = new HashMap<>();
        int total = 0;

        for (Object[] result : reactionCounts) {
            ReactionType type = (ReactionType) result[0];
            Long count = (Long) result[1];
            countsMap.put(type.name(), count.intValue());
            total += count.intValue();
        }

        String userReaction = null;
        if (userId != null) {
            Optional<Reaction> userReactionOpt = reactionRepository.findByPostIdAndUserId(postId, userId);
            if (userReactionOpt.isPresent()) {
                userReaction = userReactionOpt.get().getType().name();
            }
        }

        return ReactionStatsDto.builder()
                .reactionCounts(countsMap)
                .totalReactions(total)
                .userReaction(userReaction)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ReactionStatsDto getReactionStatsForComment(Long commentId, Long userId) {
        List<Object[]> reactionCounts = reactionRepository.countReactionsByTypeForComment(commentId);
        Map<String, Integer> countsMap = new HashMap<>();
        int total = 0;

        for (Object[] result : reactionCounts) {
            ReactionType type = (ReactionType) result[0];
            Long count = (Long) result[1];
            countsMap.put(type.name(), count.intValue());
            total += count.intValue();
        }

        String userReaction = null;
        if (userId != null) {
            Optional<Reaction> userReactionOpt = reactionRepository.findByCommentIdAndUserId(commentId, userId);
            if (userReactionOpt.isPresent()) {
                userReaction = userReactionOpt.get().getType().name();
            }
        }

        return ReactionStatsDto.builder()
                .reactionCounts(countsMap)
                .totalReactions(total)
                .userReaction(userReaction)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReactionDto> getReactionsForPost(Long postId) {
        return reactionRepository.findByPostId(postId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReactionDto> getReactionsForComment(Long commentId) {
        return reactionRepository.findByCommentId(commentId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private ReactionDto convertToDto(Reaction reaction) {
        ReactionDto dto = modelMapper.map(reaction, ReactionDto.class);
        dto.setUserName(reaction.getUser().getUsername());
        return dto;
    }
}