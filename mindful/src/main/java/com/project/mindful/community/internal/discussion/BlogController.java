package com.project.mindful.community.internal.discussion;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.accounts.AccountLookup;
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
    private final AccountLookup userRepo;

    @PostMapping
    public ResponseEntity<BlogDto> create(@RequestBody BlogDto dto, Principal principal) {
        String email = principal.getName();
        Account user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        dto.setAuthorId(user.id());
        return ResponseEntity.ok(blogService.createBlog(dto));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<BlogDto>> getMyBlogs(Principal principal) {
        String email = principal.getName();
        Account user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(blogService.getBlogsByUser(user.id()));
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
                        org.springframework.http.HttpStatus.UNAUTHORIZED)).id());
        return ResponseEntity.noContent().build();
    }
}
