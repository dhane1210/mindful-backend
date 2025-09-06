package com.project.mindful.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.enums.BadgeTier;
import com.project.mindful.models.Community;
import com.project.mindful.models.CommunityMember;
import com.project.mindful.models.NlpResult;
import com.project.mindful.models.User;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.NlpResultRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.CommunityService;
import com.project.mindful.services.DoctorService;
import com.project.mindful.services.NlpService;
import com.project.mindful.services.JwtService;
import com.project.mindful.services.impl.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DoctorController.class)
@Import(com.project.mindful.config.SecurityConfig.class)
public class DoctorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DoctorService doctorService;

    @MockBean
    private CommunityService communityService;

    @MockBean
    private NlpService nlpService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CommunityRepository communityRepository;

    @MockBean
    private NlpResultRepository nlpResultRepository;

    @MockBean
    private ModelMapper modelMapper;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    private DoctorProfileDto doctorProfileDto;
    private User user;
    private UserDetails userDetails;
    private Community community;
    private CommunityMember communityMember;
    private UserDto userDto;
    private NlpResult nlpResult;
    private NlpResultDto nlpResultDto;

    @BeforeEach
    void setUp() {
        // Initialize test data
        userDto = new UserDto();
        userDto.setId(1L);
        userDto.setUsername("doctor");
        userDto.setEmail("doctor@gmail.com");
        userDto.setRole(com.project.mindful.enums.Role.DOCTOR);

        doctorProfileDto = new DoctorProfileDto();
        doctorProfileDto.setId(1L);
        doctorProfileDto.setLicenseNo("LIC123");
        doctorProfileDto.setSpecialty("Psychiatry");
        doctorProfileDto.setXpPoints(100);
        doctorProfileDto.setBadgeTier(BadgeTier.NOVICE);
        doctorProfileDto.setUser(userDto);

        user = new User();
        user.setId(2L);
        user.setEmail("patient@gmail.com");
        user.setUsername("patient");
        user.setRole(com.project.mindful.enums.Role.USER);

        userDetails = org.springframework.security.core.userdetails.User.builder()
                .username("doctor@gmail.com")
                .password("password")
                .authorities(new SimpleGrantedAuthority("ROLE_DOCTOR"))
                .build();

        community = new Community();
        community.setId(1L);
        community.setName("Test Community");
        community.setCreatedBy(user);

        communityMember = new CommunityMember();
        communityMember.setUser(user);

        userDto = new UserDto();
        userDto.setId(2L);
        userDto.setUsername("patient");
        userDto.setEmail("patient@gmail.com");
        userDto.setRole(com.project.mindful.enums.Role.USER);

        nlpResult = new NlpResult();
        nlpResult.setId(1L);
        nlpResult.setSourceId(1L);
        nlpResult.setContentType(NlpResult.ContentType.BLOG);
        nlpResult.setUser(user);
        nlpResult.setCommunity(community);
        nlpResult.setAnalyzedText("Sample text");
        nlpResult.setPrediction("Positive");
        nlpResult.setConfidenceScore(0.85);
        nlpResult.setCreatedAt(Instant.now());

        nlpResultDto = new NlpResultDto();
        nlpResultDto.setId(1L);
        nlpResultDto.setSourceId(1L);
        nlpResultDto.setContentType(NlpResult.ContentType.BLOG);
        nlpResultDto.setUserId(2L);
        nlpResultDto.setCommunityId(1L);
        nlpResultDto.setAnalyzedText("Sample text");
        nlpResultDto.setPrediction("Positive");
        nlpResultDto.setConfidenceScore(0.85);
        nlpResultDto.setCreatedAt(Instant.now());
    }

    @Test
    void testGetDoctor_Success_Returns200() throws Exception {
        // Arrange
        when(doctorService.getDoctorProfile(1L)).thenReturn(doctorProfileDto);

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

//    @Test
//    void testAwardBadge_Success_Returns200() throws Exception {
//        // Arrange
//        doNothing().when(doctorService).awardBadge(1L, eq(BadgeTier.EXPERT));
//
//        // Act & Assert
//        mockMvc.perform(post("/api/doctors/1/badge")
//                        .param("tier", "EXPERT")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
//                .andExpect(status().isOk())
//                .andExpect(content().string("Badge awarded"));
//    }

    @Test
    void testGetDoctorProfile_Success_Returns200() throws Exception {
        // Arrange
        when(doctorService.getDoctorProfile(1L)).thenReturn(doctorProfileDto);

        // Act & Assert
        mockMvc.perform(get("/api/doctors/profile/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetDoctorStats_Success_Returns200() throws Exception {
        // Arrange
        when(communityRepository.findByCreatedBy_Id(1L)).thenReturn(Collections.singletonList(community));
        when(nlpResultRepository.findByCommunityIdIn(anyList())).thenReturn(Collections.singletonList(nlpResult));
        community.setMembers(Collections.singletonList(communityMember));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/stats")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetDoctorPatients_Success_Returns200() throws Exception {
        // Arrange
        when(communityRepository.findByCreatedBy_Id(1L)).thenReturn(Collections.singletonList(community));
        community.setMembers(Collections.singletonList(communityMember));
        when(modelMapper.map(user, UserDto.class)).thenReturn(userDto);

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/patients")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetDoctorPatients_Error_Returns500() throws Exception {
        // Arrange
        when(communityRepository.findByCreatedBy_Id(1L)).thenThrow(new RuntimeException("Database error"));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/patients")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void testGetPatientAnalyses_Success_Returns200() throws Exception {
        // Arrange
        when(communityRepository.findByCreatedBy_Id(1L)).thenReturn(Collections.singletonList(community));
        community.setMembers(Collections.singletonList(communityMember));
        when(nlpService.getResultsByUser(2L)).thenReturn(Collections.singletonList(nlpResultDto));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/patients/2/analyses")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetPatientAnalyses_NoAccess_Returns403() throws Exception {
        // Arrange
        when(communityRepository.findByCreatedBy_Id(1L)).thenReturn(Collections.singletonList(community));
        community.setMembers(Collections.emptyList()); // No members, so no access

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/patients/2/analyses")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }
}