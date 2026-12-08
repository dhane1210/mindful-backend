package com.project.mindful.analysis.internal.controllers;

import com.project.mindful.analysis.internal.dtos.AnalyzeRequest;
import com.project.mindful.analysis.internal.dtos.NlpResultDto;
import com.project.mindful.accounts.RequestAccount;
import com.project.mindful.analysis.internal.services.NlpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/nlp")
@RequiredArgsConstructor
public class NlpController {
    private final NlpService nlpService;
    private final RequestAccount requestAccount;

    @PostMapping("/analyze")
    public NlpResultDto analyzeText(@RequestBody AnalyzeRequest request, Principal principal) {
        return nlpService.analyzeText(request, callerId(principal));
    }

    @GetMapping("/user/{userId}")
    public List<NlpResultDto> getResultsByUser(@PathVariable Long userId, Principal principal) {
        return nlpService.getResultsByUser(userId, callerId(principal));
    }

    @GetMapping("/community/{communityId}")
    public List<NlpResultDto> getResultsByCommunity(@PathVariable Long communityId, Principal principal) {
        return nlpService.getResultsByCommunity(communityId, callerId(principal));
    }

    @GetMapping("/prediction/{prediction}")
    public List<NlpResultDto> getResultsByPrediction(@PathVariable String prediction, Principal principal) {
        return nlpService.getResultsByPrediction(prediction, callerId(principal));
    }

    @GetMapping("/{id}")
    public NlpResultDto getResultById(@PathVariable Long id, Principal principal) {
        return nlpService.getResultById(id, callerId(principal));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> analysisError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).build();
    }

    private long callerId(Principal principal) {
        Long id = requestAccount.id(principal);
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }
}
