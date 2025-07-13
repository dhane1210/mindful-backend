package com.project.mindful.controllers;

import com.project.mindful.dtos.NLPResultDto;
import com.project.mindful.services.NLPService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nlp")
@RequiredArgsConstructor
public class NLPController {
    private final NLPService nlpService;

    @PostMapping("/predict")
    public ResponseEntity<?> receiveNlpPrediction(@RequestBody NLPResultDto dto) {
        nlpService.savePrediction(dto);
        return ResponseEntity.ok("Saved");
    }
}
