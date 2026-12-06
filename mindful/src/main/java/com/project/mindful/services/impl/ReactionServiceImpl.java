// ReactionServiceImpl.java - New service implementation
package com.project.mindful.services.impl;

import com.project.mindful.dtos.ReactionDto;
import com.project.mindful.dtos.ReactionStatsDto;
import com.project.mindful.enums.ReactionType;
import com.project.mindful.models.Comment;
import com.project.mindful.models.Post;
import com.project.mindful.models.Reaction;
import com.project.mindful.repositories.CommentRepository;
import com.project.mindful.repositories.ReactionRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.ReactionService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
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
    private final DiscussionAccess access;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public ReactionDto addReaction(ReactionDto dto, Long callerId) {
        if ((dto.getPostId() == null) == (dto.getCommentId() == null) || dto.getType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Comment comment = dto.getCommentId() == null ? null : access.comment(dto.getCommentId());
        Post post = comment == null ? access.post(dto.getPostId()) : comment.getPost();
        access.requireMember(post, callerId);

        Optional<Reaction> previous = comment == null
                ? reactionRepository.findByPostIdAndUserId(post.getId(), callerId)
                : reactionRepository.findByCommentIdAndUserId(comment.getId(), callerId);
        Reaction reaction = previous.orElseGet(() -> Reaction.builder()
                .user(userRepository.getReferenceById(callerId))
                .post(comment == null ? post : null)
                .comment(comment)
                .build());
        reaction.setType(dto.getType());
        return convertToDto(reactionRepository.save(reaction));
    }

    @Override
    @Transactional
    public void removeReaction(Long reactionId, Long callerId) {
        Reaction reaction = reactionRepository.findById(reactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Post post = reaction.getComment() == null ? access.post(reaction.getPost().getId())
                : access.comment(reaction.getComment().getId()).getPost();
        access.requireMember(post, callerId);
        if (!reaction.getUser().getId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        reactionRepository.delete(reaction);
    }

    @Override
    @Transactional(readOnly = true)
    public ReactionStatsDto getReactionStatsForPost(Long postId, Long userId) {
        Post post = access.post(postId);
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
        if (access.permits(post, userId)) {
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
        Post post = access.comment(commentId).getPost();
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
        if (access.permits(post, userId)) {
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
    public List<ReactionDto> getReactionsForPost(Long postId, Long callerId) {
        access.requireMember(access.post(postId), callerId);
        return reactionRepository.findByPostIdAndUserId(postId, callerId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReactionDto> getReactionsForComment(Long commentId, Long callerId) {
        access.requireMember(access.comment(commentId).getPost(), callerId);
        return reactionRepository.findByCommentIdAndUserId(commentId, callerId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private ReactionDto convertToDto(Reaction reaction) {
        ReactionDto dto = modelMapper.map(reaction, ReactionDto.class);
        dto.setUserName(reaction.getUser().getDisplayUsername());
        return dto;
    }
}