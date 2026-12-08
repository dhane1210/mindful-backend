package com.project.mindful.controllers;

import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.accounts.DoctorProfiles;
import com.project.mindful.accounts.RequestAccount;
import com.project.mindful.accounts.internal.config.SecurityConfig;
import com.project.mindful.accounts.internal.controllers.DoctorProfileController;
import com.project.mindful.accounts.internal.dtos.DoctorProfileDto;
import com.project.mindful.accounts.internal.dtos.RosterUserDto;
import com.project.mindful.accounts.internal.enums.BadgeTier;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.services.DoctorService;
import com.project.mindful.accounts.internal.services.JwtService;
import com.project.mindful.accounts.internal.services.impl.UserDetailsServiceImpl;
import com.project.mindful.analysis.AnalysisQueries;
import com.project.mindful.community.CommunityQueries;
import com.project.mindful.community.CommunityQueries.CommunityMembership;
import com.project.mindful.doctorportal.internal.DoctorPortalController;
import com.project.mindful.scheduling.DoctorAvailability;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({DoctorProfileController.class, DoctorPortalController.class})
@Import(SecurityConfig.class)
class DoctorControllerTest {
    @Autowired private MockMvc mvc;
    @MockBean private DoctorService doctorService;
    @MockBean private DoctorProfiles doctors;
    @MockBean private DoctorAvailability availability;
    @MockBean private AccountLookup accounts;
    @MockBean private RequestAccount requestAccount;
    @MockBean private CommunityQueries communities;
    @MockBean private AnalysisQueries analysis;
    @MockBean private JwtService jwtService;
    @MockBean private UserDetailsServiceImpl userDetailsService;

    private DoctorProfileDto doctorProfile;
    private UserDetails doctor;

    @BeforeEach
    void setUp() {
        doctorProfile = DoctorProfileDto.builder().id(1L).licenseNo("LIC123").specialty("Psychiatry")
                .xpPoints(100).badgeTier(BadgeTier.NOVICE).user(new RosterUserDto(1L, "doctor", Role.DOCTOR, null))
                .build();
        doctor = org.springframework.security.core.userdetails.User.withUsername("doctor@gmail.com")
                .password("password").roles("DOCTOR").build();
        when(requestAccount.id(any())).thenReturn(1L);
        when(accounts.findById(2L)).thenReturn(Optional.of(new Account(2L, "patient", false, "USER", null)));
    }

    @Test
    void testGetDoctor_Success_Returns200() throws Exception {
        when(doctorService.getDoctorProfile(1L)).thenReturn(doctorProfile);

        mvc.perform(get("/api/doctors/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("DOCTOR"));
    }

    @Test
    void testGetDoctorProfile_Success_Returns200() throws Exception {
        when(doctorService.getDoctorProfile(1L)).thenReturn(doctorProfile);

        mvc.perform(get("/api/doctors/profile/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.badgeTier").value("NOVICE"));
    }

    @Test
    void testGetDoctorStats_Success_Returns200() throws Exception {
        stubSharedPatient();

        mvc.perform(get("/api/doctors/1/stats").with(user(doctor))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCommunities").value(2))
                .andExpect(jsonPath("$.totalMembers").value(2))
                .andExpect(jsonPath("$.totalPatients").value(1));
    }

    @Test
    void testGetDoctorPatients_Success_Returns200() throws Exception {
        stubSharedPatient();

        mvc.perform(get("/api/doctors/1/patients").with(user(doctor))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("patient"))
                .andExpect(jsonPath("$[0].role").value("USER"));
    }

    @Test
    void testGetDoctorPatients_Error_Returns500() throws Exception {
        when(communities.membershipsByCreator(1L)).thenThrow(new RuntimeException("Database error"));

        mvc.perform(get("/api/doctors/1/patients").with(user(doctor))).andExpect(status().isInternalServerError());
    }

    @Test
    void testDoctorCannotReadIndividualAnalysisEvenWithCommunityMembership() throws Exception {
        stubSharedPatient();

        mvc.perform(get("/api/doctors/1/patients/2/analyses").with(user(doctor))).andExpect(status().isForbidden());
        verifyNoInteractions(analysis);
    }

    @Test
    void testAnonymousCannotReadIndividualAnalysis() throws Exception {
        mvc.perform(get("/api/doctors/1/patients/2/analyses")).andExpect(status().isUnauthorized());
        verifyNoInteractions(analysis);
    }

    private void stubSharedPatient() {
        when(communities.membershipsByCreator(1L)).thenReturn(List.of(
                new CommunityMembership(1L, List.of(2L)),
                new CommunityMembership(2L, List.of(2L))));
    }
}
