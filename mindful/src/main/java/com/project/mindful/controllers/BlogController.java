package com.project.mindful.controllers;

import com.project.mindful.dtos.BlogDto;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.BlogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/blogs")
@RequiredArgsConstructor
public class BlogController {
    private final BlogService blogService;
    private final UserRepository userRepo;

    @PostMapping
    public ResponseEntity<BlogDto> create(@RequestBody BlogDto dto, Principal principal) {
        String email = principal.getName();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        dto.setAuthorId(user.getId());
        return ResponseEntity.ok(blogService.createBlog(dto));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<BlogDto>> getMyBlogs(Principal principal) {
        String email = principal.getName();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(blogService.getBlogsByUser(user.getId()));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<List<BlogDto>> getBlogsByCommunity(@PathVariable Long communityId) {
        return ResponseEntity.ok(blogService.getBlogsByCommunity(communityId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BlogDto> getBlogById(@PathVariable Long id) {
        return ResponseEntity.ok(blogService.getBlogById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBlog(@PathVariable Long id, Principal principal) {
        blogService.deleteBlog(id, userRepo.findByEmail(principal.getName())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED)).getId());
        return ResponseEntity.noContent().build();
    }
}
