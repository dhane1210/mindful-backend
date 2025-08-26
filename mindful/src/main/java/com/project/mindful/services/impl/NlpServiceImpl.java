package com.project.mindful.services.impl;


import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.models.NlpResult;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.NlpResultRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.NlpService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NlpServiceImpl implements NlpService {

    private final NlpResultRepository nlpResultRepository;
    private final UserRepository userRepository;
    private final CommunityRepository communityRepository;
    private final ModelMapper modelMapper;
    private final RestTemplate restTemplate;

    @Value("${nlp.service.url:http://localhost:5000/predict}")
    private String nlpServiceUrl;

    @Override
    public NlpResultDto analyzeText(String text, Long sourceId, NlpResult.ContentType contentType,
                                    Long userId, Long communityId) {

        // Call Flask NLP service
        FlaskNlpRequest request = new FlaskNlpRequest(text);
        FlaskNlpResponse response = restTemplate.postForObject(
                nlpServiceUrl, request, FlaskNlpResponse.class);

        if (response == null) {
            throw new RuntimeException("NLP service returned null response");
        }

        // Save result to database
        NlpResult nlpResult = NlpResult.builder()
                .sourceId(sourceId)
                .contentType(contentType != null ? contentType : NlpResult.ContentType.POST) // default fallback
                .user(userId != null ? userRepository.findById(userId).orElse(null) : null)
                .community(communityId != null ? communityRepository.findById(communityId).orElse(null) : null)
                .analyzedText(text.length() > 5000 ? text.substring(0, 5000) : text)
                .prediction(response.getPrediction())
                .confidenceScore(response.getConfidence())
                .build();

        NlpResult savedResult = nlpResultRepository.save(nlpResult);
        return convertToDto(savedResult);
    }

    @Override
    public List<NlpResultDto> getResultsByUser(Long userId) {
        return nlpResultRepository.findByUserId(userId).stream()
                .map(this::convertToDto)
                .toList();
    }

    @Override
    public List<NlpResultDto> getResultsByCommunity(Long communityId) {
        return nlpResultRepository.findByCommunityId(communityId).stream()
                .map(this::convertToDto)
                .toList();
    }

    @Override
    public List<NlpResultDto> getResultsByPrediction(String prediction) {
        return nlpResultRepository.findByPrediction(prediction).stream()
                .map(this::convertToDto)
                .toList();
    }

    @Override
    public NlpResultDto getResultById(Long id) {
        return nlpResultRepository.findById(id)
                .map(this::convertToDto)
                .orElseThrow(() -> new RuntimeException("NLP result not found"));
    }

    private NlpResultDto convertToDto(NlpResult nlpResult) {
        NlpResultDto dto = modelMapper.map(nlpResult, NlpResultDto.class);
        if (nlpResult.getUser() != null) {
            dto.setUserId(nlpResult.getUser().getId());
        }
        if (nlpResult.getCommunity() != null) {
            dto.setCommunityId(nlpResult.getCommunity().getId());
        }
        return dto;
    }

    // Inner classes for Flask API communication
    private static class FlaskNlpRequest {
        private String text;

        public FlaskNlpRequest(String text) {
            this.text = text;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }
    }

    private static class FlaskNlpResponse {
        private String prediction;
        private Double confidence;

        public String getPrediction() {
            return prediction;
        }

        public void setPrediction(String prediction) {
            this.prediction = prediction;
        }

        public Double getConfidence() {
            return confidence;
        }

        public void setConfidence(Double confidence) {
            this.confidence = confidence;
        }
    }
}