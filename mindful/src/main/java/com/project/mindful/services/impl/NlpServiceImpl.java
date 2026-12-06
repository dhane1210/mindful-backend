package com.project.mindful.services.impl;

import com.project.mindful.dtos.AnalyzeRequest;
import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.models.Community;
import com.project.mindful.models.NlpResult;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.BlogRepository;
import com.project.mindful.repositories.NlpResultRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.services.CommunityAccess;
import com.project.mindful.services.NlpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NlpServiceImpl implements NlpService {
    private final NlpResultRepository nlpResultRepository;
    private final PostRepository postRepository;
    private final BlogRepository blogRepository;
    private final CommunityAccess communityAccess;
    private final FlaskNlpClient flask;
    private final NlpResultProvenance provenance;

    @Override
    public NlpResultDto analyzeText(AnalyzeRequest request, User caller) {
        if (request.sourceId() == null || request.sourceId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        NlpResult.ContentType type = request.contentType() == null ? NlpResult.ContentType.POST : request.contentType();
        Source source = switch (type) {
            case POST -> postRepository.findById(request.sourceId())
                    .filter(post -> !Boolean.TRUE.equals(post.getIsDeleted()))
                    .map(post -> new Source(post.getAuthor(), post.getCommunity(), post.getBody()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            case BLOG -> blogRepository.findById(request.sourceId())
                    .map(blog -> new Source(blog.getAuthor(), blog.getCommunity(), blog.getContent()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        };
        Long communityId = source.community() == null ? null : source.community().getId();
        if (source.author() == null || !caller.getId().equals(source.author().getId())
                || (request.communityId() != null && !Objects.equals(request.communityId(), communityId))
                || (communityId != null && !communityAccess.permits(communityId, caller.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        FlaskNlpClient.Prediction prediction = flask.predict(source.text());
        NlpResult result = NlpResult.builder()
                .sourceId(request.sourceId())
                .contentType(type)
                .user(caller)
                .community(source.community())
                .analyzedText(source.text())
                .confidenceScore(prediction.confidence())
                .build();
        result.setPrediction(provenance.seal(result, prediction.label()));
        return toDto(nlpResultRepository.save(result), prediction.label());
    }

    @Override
    public List<NlpResultDto> getResultsByUser(long userId, long callerId) {
        if (userId != callerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return verifiedResults(nlpResultRepository.findByUserId(callerId));
    }

    @Override
    public List<NlpResultDto> getResultsByCommunity(long communityId, long callerId) {
        return verifiedResults(nlpResultRepository.findByUserIdAndCommunityId(callerId, communityId));
    }

    @Override
    public List<NlpResultDto> getResultsByPrediction(String prediction, long callerId) {
        return nlpResultRepository.findByUserId(callerId).stream()
                .filter(result -> provenance.verifiedLabel(result).filter(prediction::equals).isPresent())
                .map(result -> toDto(result, prediction))
                .toList();
    }

    @Override
    public NlpResultDto getResultById(long id, long callerId) {
        return nlpResultRepository.findByIdAndUserId(id, callerId)
                .flatMap(this::verifiedResult)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private List<NlpResultDto> verifiedResults(List<NlpResult> results) {
        return results.stream().flatMap(result -> verifiedResult(result).stream()).toList();
    }

    private Optional<NlpResultDto> verifiedResult(NlpResult result) {
        return provenance.verifiedLabel(result).map(label -> toDto(result, label));
    }

    private NlpResultDto toDto(NlpResult result, String prediction) {
        return NlpResultDto.builder()
                .id(result.getId())
                .sourceId(result.getSourceId())
                .contentType(result.getContentType())
                .userId(result.getUser().getId())
                .communityId(result.getCommunity() == null ? null : result.getCommunity().getId())
                .analyzedText(result.getAnalyzedText())
                .prediction(prediction)
                .confidenceScore(result.getConfidenceScore())
                .createdAt(result.getCreatedAt())
                .build();
    }

    private record Source(User author, Community community, String text) {
    }
}
