package com.project.mindful.controllers;

import com.project.mindful.dtos.AnalyzeRequest;
import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.NlpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/nlp")
@RequiredArgsConstructor
public class NlpController {
    private final NlpService nlpService;
    private final UserRepository userRepository;

    @PostMapping("/analyze")
    public NlpResultDto analyzeText(@RequestBody AnalyzeRequest request, Principal principal) {
        return nlpService.analyzeText(request, caller(principal));
    }

    @GetMapping("/user/{userId}")
    public List<NlpResultDto> getResultsByUser(@PathVariable Long userId, Principal principal) {
        return nlpService.getResultsByUser(userId, caller(principal).getId());
    }

    @GetMapping("/community/{communityId}")
    public List<NlpResultDto> getResultsByCommunity(@PathVariable Long communityId, Principal principal) {
        return nlpService.getResultsByCommunity(communityId, caller(principal).getId());
    }

    @GetMapping("/prediction/{prediction}")
    public List<NlpResultDto> getResultsByPrediction(@PathVariable String prediction, Principal principal) {
        return nlpService.getResultsByPrediction(prediction, caller(principal).getId());
    }

    @GetMapping("/{id}")
    public NlpResultDto getResultById(@PathVariable Long id, Principal principal) {
        return nlpService.getResultById(id, caller(principal).getId());
    }

    private User caller(Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
