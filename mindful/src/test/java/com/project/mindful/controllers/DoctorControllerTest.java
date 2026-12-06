package com.project.mindful.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.accounts.internal.dtos.DoctorProfileDto;
import com.project.mindful.analysis.internal.dtos.NlpResultDto;
import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.enums.BadgeTier;
import com.project.mindful.community.internal.membership.Community;
import com.project.mindful.community.internal.membership.CommunityMember;
import com.project.mindful.analysis.internal.models.NlpResult;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.community.CommunityQueries;
import com.project.mindful.community.CommunityQueries.CommunityMembership;
import com.project.mindful.analysis.internal.repositories.NlpResultRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.community.internal.membership.CommunityService;
import com.project.mindful.accounts.internal.services.DoctorService;
import com.project.mindful.analysis.internal.services.NlpService;
import com.project.mindful.accounts.internal.services.JwtService;
import com.project.mindful.accounts.internal.services.impl.UserDetailsServiceImpl;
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
@Import(com.project.mindful.accounts.internal.config.SecurityConfig.class)
public class DoctorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DoctorService doctorService;
    @MockBean
    private com.project.mindful.scheduling.DoctorAvailability availability;

    @MockBean
    private CommunityService communityService;

    @MockBean
    private NlpService nlpService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CommunityQueries communityRepository;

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
        userDto.setRole(com.project.mindful.accounts.internal.enums.Role.DOCTOR);

        doctorProfileDto = new DoctorProfileDto();
        doctorProfileDto.setId(1L);
        doctorProfileDto.setLicenseNo("LIC123");
        doctorProfileDto.setSpecialty("Psychiatry");
        doctorProfileDto.setXpPoints(100);
        doctorProfileDto.setBadgeTier(BadgeTier.NOVICE);
        doctorProfileDto.setUser(new com.project.mindful.dtos.RosterUserDto(1L, "doctor", userDto.getRole(), null));

        user = new User();
        user.setId(2L);
        user.setEmail("patient@gmail.com");
        user.setUsername("patient");
        user.setRole(com.project.mindful.accounts.internal.enums.Role.USER);

        userDetails = org.springframework.security.core.userdetails.User.builder()
                .username("doctor@gmail.com")
                .password("password")
                .authorities(new SimpleGrantedAuthority("ROLE_DOCTOR"))
                .build();

        User doctor = new User();
        doctor.setId(1L);
        when(userRepository.findById(user.getId())).thenReturn(java.util.Optional.of(user));
        when(userRepository.findByEmail("doctor@gmail.com")).thenReturn(java.util.Optional.of(doctor));

        community = new Community();
        community.setId(1L);
        community.setName("Test Community");
        community.setCreatedById(user.getId());

        communityMember = new CommunityMember();

        userDto = new UserDto();
        userDto.setId(2L);
        userDto.setUsername("patient");
        userDto.setEmail("patient@gmail.com");
        userDto.setRole(com.project.mindful.accounts.internal.enums.Role.USER);

        nlpResult = new NlpResult();
        nlpResult.setId(1L);
        nlpResult.setSourceId(1L);
        nlpResult.setContentType(NlpResult.ContentType.BLOG);
        nlpResult.setUserId(user.getId());
        nlpResult.setCommunityId(community.getId());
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
        when(communityRepository.membershipsByCreator(1L)).thenReturn(List.of(new CommunityMembership(community.getId(), List.of(user.getId()))));
        community.setMembers(Collections.singletonList(communityMember));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/stats")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(userDetails))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetDoctorPatients_Success_Returns200() throws Exception {
        // Arrange
        when(communityRepository.membershipsByCreator(1L)).thenReturn(List.of(new CommunityMembership(community.getId(), List.of(user.getId()))));
        community.setMembers(Collections.singletonList(communityMember));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/patients")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(userDetails))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetDoctorPatients_Error_Returns500() throws Exception {
        // Arrange
        when(communityRepository.membershipsByCreator(1L)).thenThrow(new RuntimeException("Database error"));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/1/patients")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(userDetails))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void testDoctorCannotReadIndividualAnalysisEvenWithCommunityMembership() throws Exception {
        community.setMembers(Collections.singletonList(communityMember));
        mockMvc.perform(get("/api/doctors/1/patients/2/analyses")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(userDetails)))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.verifyNoInteractions(nlpService);
    }

    @Test
    void testAnonymousCannotReadIndividualAnalysis() throws Exception {
        mockMvc.perform(get("/api/doctors/1/patients/2/analyses"))
                .andExpect(status().isUnauthorized());
        org.mockito.Mockito.verifyNoInteractions(nlpService);
    }
}
