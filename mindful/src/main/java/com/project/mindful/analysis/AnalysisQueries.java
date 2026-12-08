package com.project.mindful.analysis;

import com.project.mindful.accounts.RequestAccount;
import com.project.mindful.analysis.internal.repositories.NlpResultRepository;
import com.project.mindful.analysis.internal.services.impl.NlpResultProvenance;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalysisQueries {
    private final RequestAccount accounts;
    private final NlpResultRepository results;
    private final NlpResultProvenance provenance;

    public List<Summary> summaries(Principal caller) {
        return results.findByUserId(callerId(caller)).stream()
                .flatMap(result -> provenance.verifiedLabel(result).stream()
                        .map(label -> new Summary(result.getId(), result.getCommunityId(), label, result.getCreatedAt())))
                .toList();
    }

    public CommunityAggregate communityAggregate(Principal caller, long communityId) {
        var distribution = results.findByUserIdAndCommunityId(callerId(caller), communityId).stream()
                .flatMap(result -> provenance.verifiedLabel(result).stream())
                .collect(Collectors.groupingBy(label -> label, Collectors.counting()));
        long count = distribution.values().stream().mapToLong(Long::longValue).sum();
        return new CommunityAggregate(count, distribution);
    }

    private long callerId(Principal caller) {
        Long id = accounts.id(caller);
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    public record Summary(Long id, Long communityId, String prediction, Instant createdAt) {}

    public record CommunityAggregate(long count, Map<String, Long> predictionDistribution) {
        public CommunityAggregate {
            predictionDistribution = Map.copyOf(predictionDistribution);
        }
    }
}
