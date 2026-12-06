package com.project.mindful.controllers;

import com.project.mindful.community.internal.discussion.PostController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.community.internal.discussion.PostDto;
import com.project.mindful.accounts.internal.services.JwtService;
import com.project.mindful.community.internal.discussion.PostService;
import com.project.mindful.accounts.internal.services.impl.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = PostController.class, excludeAutoConfiguration = SecurityAutoConfiguration.class)
public class PostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PostService postService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    private PostDto postDto;
    private MockMultipartFile imageFile;
    private MockMultipartFile dtoPart;

    @BeforeEach
    void setUp() {
        // Initialize test data
        postDto = new PostDto();
        postDto.setId(1L);
        postDto.setCommunityId(1L);
        postDto.setAuthorId(1L);
        postDto.setTitle("Test Post");
        postDto.setBody("This is a test post body");
        postDto.setAnonymous(false);
        postDto.setAuthorName("testuser");
        postDto.setImageUrl("http://example.com/test.jpg");
        postDto.setCreatedAt(Instant.now());

        // Mock image file
        imageFile = new MockMultipartFile("image", "test.jpg", "image/jpeg", "test image content".getBytes());

        // Mock DTO part as JSON
        try {
            dtoPart = new MockMultipartFile("dto", "dto.json", "application/json",
                    objectMapper.writeValueAsString(postDto).getBytes());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create mock DTO part", e);
        }
    }

    @Test
    void testCreatePost_Success_Returns200() throws Exception {
        // Arrange
        when(postService.createPost(any(PostDto.class), any())).thenReturn(postDto);

        // Act & Assert
        mockMvc.perform(multipart("/api/posts")
                        .file(dtoPart)
                        .file(imageFile)
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()) // Add CSRF token as fallback
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testGetPostsByCommunity_Success_Returns200() throws Exception {
        // Arrange
        when(postService.getPostsByCommunity(anyLong())).thenReturn(Collections.singletonList(postDto));

        // Act & Assert
        mockMvc.perform(get("/api/posts/community/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testGetPostById_Success_Returns200() throws Exception {
        // Arrange
        when(postService.getPostById(anyLong())).thenReturn(postDto);

        // Act & Assert
        mockMvc.perform(get("/api/posts/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void testUpdatePost_Success_Returns200() throws Exception {
        // Arrange
        when(postService.updatePost(anyLong(), any(PostDto.class), any())).thenReturn(postDto);

        // Act & Assert
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/posts/1")
                        .file(dtoPart)
                        .file(imageFile)
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()) // Add CSRF token as fallback
                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

//    @Test
//    void testDeletePost_Success_Returns204() throws Exception {
//        // Arrange
//        // No return value needed for deletePost as it returns void
//        when(postService.deletePost(anyLong())).thenReturn(null);
//
//        // Act & Assert
//        mockMvc.perform(delete("/api/posts/1")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .with(user("testuser@gmail.com").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
//                .andExpect(status().isNoContent());
//    }
}