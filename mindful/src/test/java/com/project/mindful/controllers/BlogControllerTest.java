package com.project.mindful.controllers;

import com.project.mindful.accounts.AccountLookup.Account;

import com.project.mindful.community.internal.discussion.BlogController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.community.internal.discussion.BlogDto;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.community.internal.discussion.BlogService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BlogController.class)
@Import(com.project.mindful.accounts.internal.config.SecurityConfig.class)
public class BlogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BlogService blogService;

    @MockBean
    private AccountLookup userRepository;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    private BlogDto blogDto;
    private User user;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        // Initialize test data
        blogDto = new BlogDto();
        blogDto.setId(1L);
        blogDto.setTitle("Test Blog");
        blogDto.setContent("This is a test blog content");
        blogDto.setAuthorId(1L);
        blogDto.setAuthorName("testuser");
        blogDto.setCommunityId(1L);
        blogDto.setAnonymous(false);
        blogDto.setCreatedAt(Instant.now());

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
    }

    @Test
    void testCreateBlog_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(blogService.createBlog(any(BlogDto.class))).thenReturn(blogDto);

        // Act & Assert
        mockMvc.perform(post("/api/blogs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blogDto))
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testGetMyBlogs_Success_Returns200() throws Exception {
        // Arrange
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(blogService.getBlogsByUser(1L)).thenReturn(Collections.singletonList(blogDto));

        // Act & Assert
        mockMvc.perform(get("/api/blogs/mine")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testGetBlogsByCommunity_Success_Returns200() throws Exception {
        // Arrange
        when(blogService.getBlogsByCommunity(anyLong())).thenReturn(Collections.singletonList(blogDto));

        // Act & Assert
        mockMvc.perform(get("/api/blogs/community/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void testGetBlogById_Success_Returns200() throws Exception {
        // Arrange
        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
        when(blogService.getBlogById(anyLong())).thenReturn(blogDto);

        // Act & Assert
        mockMvc.perform(get("/api/blogs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

//    @Test
//    void testDeleteBlog_Success_Returns204() throws Exception {
//        // Arrange
//        when(userDetailsService.loadUserByUsername("testuser@gmail.com")).thenReturn(userDetails);
//        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(new Account(user.getId(), user.getDisplayUsername(), false, "USER", user.getCreatedAt())));
//        when(blogService.deleteBlog(anyLong())).thenReturn(null);
//
//        // Act & Assert
//        mockMvc.perform(delete("/api/blogs/1")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .with(SecurityMockMvcRequestPostProcessors.csrf())
//                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
//                .andExpect(status().isNoContent());
//    }
}