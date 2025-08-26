package com.project.mindful.controllers;


import com.project.mindful.dtos.AnalyzeRequest;
import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.models.NlpResult;
import com.project.mindful.services.NlpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nlp")
@RequiredArgsConstructor
public class NlpController {

    private final NlpService nlpService;

    @PostMapping("/analyze")
    public ResponseEntity<NlpResultDto> analyzeText(@RequestBody AnalyzeRequest request) {
        NlpResultDto result = nlpService.analyzeText(
                request.getText(),
                request.getSourceId(),
                request.getContentType(),
                request.getUserId(),
                request.getCommunityId()
        );
        return ResponseEntity.ok(result);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NlpResultDto>> getResultsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(nlpService.getResultsByUser(userId));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<List<NlpResultDto>> getResultsByCommunity(@PathVariable Long communityId) {
        return ResponseEntity.ok(nlpService.getResultsByCommunity(communityId));
    }

    @GetMapping("/prediction/{prediction}")
    public ResponseEntity<List<NlpResultDto>> getResultsByPrediction(@PathVariable String prediction) {
        return ResponseEntity.ok(nlpService.getResultsByPrediction(prediction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NlpResultDto> getResultById(@PathVariable Long id) {
        return ResponseEntity.ok(nlpService.getResultById(id));
    }
}