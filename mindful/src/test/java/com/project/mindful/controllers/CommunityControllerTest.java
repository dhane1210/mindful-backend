package com.project.mindful.controllers;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.community.internal.membership.RosterUserDto;

import com.project.mindful.community.internal.membership.CommunityController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.community.internal.membership.CommunityDto;
import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.community.internal.membership.Community;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.community.internal.membership.CommunityService;
import com.project.mindful.accounts.internal.services.JwtService;
import com.project.mindful.accounts.internal.services.impl.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommunityController.class)
@Import(com.project.mindful.accounts.internal.config.SecurityConfig.class)
public class CommunityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CommunityService communityService;

    @MockBean
    private AccountLookup userRepository;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    private CommunityDto communityDto;
    private User user;
    private UserDetails userDetails;
    private Community community;
    private UserDto userDto;

    @BeforeEach
    void setUp() {
        // Initialize test data
        communityDto = new CommunityDto();
        communityDto.setId(1L);
        communityDto.setName("Test Community");
        communityDto.setDescription("This is a test community");
        communityDto.setTopicTag("test");
        communityDto.setCreatedBy(1L);
        communityDto.setCreatedAt(Instant.now());

        // Initialize mock user
        user = new User();
        user.setId(1L);
        user.setEmail("testuser@gmail.com");
        user.setUsername("testuser");
        user.setRole(com.project.mindful.accounts.internal.enums.Role.USER);

        // Initialize mock UserDetails for JwtFilter
        userDetails = org.springframework.security.core.userdetails.User.builder()
                .username("testuser@gmail.com")
                .password("password")
                .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                .build();

        // Initialize mock community entity
        community = new Community();
        community.setId(1L);
        community.setName("Test Community");
        community.setCreatedById(user.getId());

        // Initialize mock UserDto for members
        userDto = new UserDto();
        userDto.setId(1L);
        userDto.setUsername("testuser");
        userDto.setEmail("testuser@gmail.com");
        userDto.setRole(com.project.mindful.accounts.internal.enums.Role.USER);
    }

    @Test
    void testCreateCommunity_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(communityService.createCommunity(any(CommunityDto.class))).thenReturn(communityDto);

        // Act & Assert
        mockMvc.perform(post("/api/communities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(communityDto))
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testJoinCommunity_AuthenticatedUser_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        doNothing().when(communityService).joinCommunity(1L, 1L); // Fixed: Use doNothing for void method

        // Act & Assert
        mockMvc.perform(post("/api/communities/1/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Joined community successfully"));
    }

    @Test
    void testJoinCommunity_SpecificUser_Success_Returns200() throws Exception {
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        // Arrange
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        doNothing().when(communityService).joinCommunity(1L, 1L); // Fixed: Use doNothing for void method

        // Act & Assert
        mockMvc.perform(post("/api/communities/1/join/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Joined successfully"));
    }

    @Test
    void testListAllCommunities_Success_Returns200() throws Exception {
        // Arrange
        when(communityService.getAllCommunities()).thenReturn(Collections.singletonList(communityDto));

        // Act & Assert
        mockMvc.perform(get("/api/communities")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetCommunityById_Success_Returns200() throws Exception {
        // Arrange
        when(communityService.getCommunity(anyLong())).thenReturn(communityDto);

        // Act & Assert
        mockMvc.perform(get("/api/communities/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetDoctorCommunities_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(communityService.getCommunitiesByCreator(1L)).thenReturn(Collections.singletonList(communityDto));

        // Act & Assert
        mockMvc.perform(get("/api/communities/mine")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testGetUserJoinedCommunities_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(communityService.getCommunitiesByUserMembership(1L)).thenReturn(Collections.singletonList(communityDto));

        // Act & Assert
        mockMvc.perform(get("/api/communities/joined")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testDeleteCommunity_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(communityService.getCommunityEntity(1L)).thenReturn(community);
        doNothing().when(communityService).deleteCommunity(anyLong());

        // Act & Assert
        mockMvc.perform(delete("/api/communities/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Community deleted successfully"));
    }

    @Test
    void testDeleteCommunity_NotCreator_Returns403() throws Exception {
        // Arrange
        User nonCreator = new User();
        nonCreator.setId(2L);
        nonCreator.setEmail("otheruser@gmail.com");
        nonCreator.setUsername("otheruser");
        nonCreator.setRole(com.project.mindful.accounts.internal.enums.Role.USER);

        when(userRepository.findByEmail("otheruser@gmail.com")).thenReturn(Optional.of(new Account(nonCreator.getId(), nonCreator.getDisplayUsername(), false, "USER", nonCreator.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("otheruser@gmail.com")).thenReturn(
                org.springframework.security.core.userdetails.User.builder()
                        .username("otheruser@gmail.com")
                        .password("password")
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                        .build());
        when(communityService.getCommunityEntity(1L)).thenReturn(community);

        // Act & Assert
        mockMvc.perform(delete("/api/communities/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("otheruser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void testGetCommunityMembers_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(communityService.getCommunityMembers(1L, user.getId())).thenReturn(
                java.util.List.of(new RosterUserDto(user.getId(), user.getDisplayUsername(), user.getRole().name(), user.getCreatedAt())));

        // Act & Assert
        mockMvc.perform(get("/api/communities/1/members")
                        .with(user("testuser@gmail.com").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testRemoveCommunityMember_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(communityService.getCommunityEntity(1L)).thenReturn(community);
        doNothing().when(communityService).removeMember(1L, 2L);

        // Act & Assert
        mockMvc.perform(delete("/api/communities/1/members/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Member removed successfully"));
    }

    @Test
    void testRemoveCommunityMember_NotCreator_Returns403() throws Exception {
        // Arrange
        User nonCreator = new User();
        nonCreator.setId(2L);
        nonCreator.setEmail("otheruser@gmail.com");
        nonCreator.setUsername("otheruser");
        nonCreator.setRole(com.project.mindful.accounts.internal.enums.Role.USER);

        when(userRepository.findByEmail("otheruser@gmail.com")).thenReturn(Optional.of(new Account(nonCreator.getId(), nonCreator.getDisplayUsername(), false, "USER", nonCreator.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("otheruser@gmail.com")).thenReturn(
                org.springframework.security.core.userdetails.User.builder()
                        .username("otheruser@gmail.com")
                        .password("password")
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                        .build());
        when(communityService.getCommunityEntity(1L)).thenReturn(community);

        // Act & Assert
        mockMvc.perform(delete("/api/communities/1/members/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("otheruser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }
}