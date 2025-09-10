//package com.project.mindful.controllers;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.project.mindful.dtos.AnalyzeRequest;
//import com.project.mindful.dtos.NlpResultDto;
//import com.project.mindful.models.NlpResult;
//import com.project.mindful.services.JwtService;
//import com.project.mindful.services.NlpService;
//import com.project.mindful.services.impl.UserDetailsServiceImpl;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
//import org.springframework.boot.test.mock.mockito.MockBean;
//import org.springframework.context.annotation.Import;
//import org.springframework.http.MediaType;
//import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
//import org.springframework.test.web.servlet.MockMvc;
//
//import java.time.Instant;
//import java.util.Collections;
//import java.util.List;
//
//import static org.mockito.ArgumentMatchers.*;
//import static org.mockito.Mockito.when;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
//
//@WebMvcTest(NlpController.class)
//@Import(com.project.mindful.config.SecurityConfig.class)
//public class NlpControllerTest {
//
//    @Autowired
//    private MockMvc mockMvc;
//
//    @MockBean
//    private NlpService nlpService;
//
//    @MockBean
//    private JwtService jwtService;
//
//    @MockBean
//    private UserDetailsServiceImpl userDetailsService;
//
//    @Autowired
//    private ObjectMapper objectMapper;
//
//    private NlpResultDto nlpResultDto;
//    private AnalyzeRequest analyzeRequest;
//
//    @BeforeEach
//    void setUp() {
//        // Initialize test data
//        nlpResultDto = new NlpResultDto();
//        nlpResultDto.setId(1L);
//        nlpResultDto.setSourceId(1L);
//        nlpResultDto.setContentType(NlpResult.ContentType.BLOG);
//        nlpResultDto.setUserId(1L);
//        nlpResultDto.setCommunityId(1L);
//        nlpResultDto.setAnalyzedText("Sample text");
//        nlpResultDto.setPrediction("Positive");
//        nlpResultDto.setConfidenceScore(0.85);
//        nlpResultDto.setCreatedAt(Instant.now());
//
//        analyzeRequest = new AnalyzeRequest();
//        analyzeRequest.setText("Sample text");
//        analyzeRequest.setSourceId(1L);
//        analyzeRequest.setContentType(NlpResult.ContentType.BLOG);
//        analyzeRequest.setUserId(1L);
//        analyzeRequest.setCommunityId(1L);
//    }
//
//    @Test
//    void testAnalyzeText_Success_Returns200() throws Exception {
//        // Arrange
//        when(nlpService.analyzeText(anyString(), anyLong(), any(NlpResult.ContentType.class), anyLong(), anyLong()))
//                .thenReturn(nlpResultDto);
//
//        // Act & Assert
//        mockMvc.perform(post("/api/nlp/analyze")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content(objectMapper.writeValueAsString(analyzeRequest))
//                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
//                .andExpect(status().isOk());
//    }
//
//    @Test
//    void testGetResultsByUser_Success_Returns200() throws Exception {
//        // Arrange
//        when(nlpService.getResultsByUser(1L)).thenReturn(Collections.singletonList(nlpResultDto));
//
//        // Act & Assert
//        mockMvc.perform(get("/api/nlp/user/1")
//                        .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk());
//    }
//
//    @Test
//    void testGetResultsByCommunity_Success_Returns200() throws Exception {
//        // Arrange
//        when(nlpService.getResultsByCommunity(1L)).thenReturn(Collections.singletonList(nlpResultDto));
//
//        // Act & Assert
//        mockMvc.perform(get("/api/nlp/community/1")
//                        .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk());
//    }
//
//    @Test
//    void testGetResultsByPrediction_Success_Returns200() throws Exception {
//        // Arrange
//        when(nlpService.getResultsByPrediction("Positive")).thenReturn(Collections.singletonList(nlpResultDto));
//
//        // Act & Assert
//        mockMvc.perform(get("/api/nlp/prediction/Positive")
//                        .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk());
//    }
//
//    @Test
//    void testGetResultById_Success_Returns200() throws Exception {
//        // Arrange
//        when(nlpService.getResultById(1L)).thenReturn(nlpResultDto);
//
//        // Act & Assert
//        mockMvc.perform(get("/api/nlp/1")
//                        .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk());
//    }
//
//    @Test
//    void testAnalyzeText_InvalidRequest_Returns400() throws Exception {
//        // Arrange
//        when(nlpService.analyzeText(anyString(), anyLong(), any(NlpResult.ContentType.class), anyLong(), anyLong()))
//                .thenThrow(new IllegalArgumentException("Invalid input"));
//
//        // Act & Assert
//        mockMvc.perform(post("/api/nlp/analyze")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content(objectMapper.writeValueAsString(analyzeRequest))
//                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
//                .andExpect(status().isBadRequest());
//    }
//
//    @Test
//    void testGetResultById_NotFound_Returns404() throws Exception {
//        // Arrange
//        when(nlpService.getResultById(1L)).thenThrow(new RuntimeException("Result not found"));
//
//        // Act & Assert
//        mockMvc.perform(get("/api/nlp/1")
//                        .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isNotFound());
//    }
//}