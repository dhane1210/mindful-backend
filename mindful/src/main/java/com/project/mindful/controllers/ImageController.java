package com.project.mindful.controllers;

import com.project.mindful.repositories.PostRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.CommunityAccess;
import com.project.mindful.services.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/uploads")
public class ImageController {
    private final StorageService storage;
    private final PostRepository posts;
    private final UserRepository users;
    private final CommunityAccess access;
    private final Set<String> publicNames;

    public ImageController(StorageService storage, PostRepository posts, UserRepository users,
                           CommunityAccess access, @Value("${mindful.upload.public-names:}") String publicNames) {
        this.storage = storage;
        this.posts = posts;
        this.users = users;
        this.access = access;
        this.publicNames = Arrays.stream(publicNames.split(",")).map(String::strip)
                .filter(name -> !name.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    @GetMapping("/{name}")
    public ResponseEntity<byte[]> legacy(@PathVariable String name, Principal principal) {
        return read(name, false, principal);
    }

    @GetMapping("/community/{name}")
    public ResponseEntity<byte[]> managed(@PathVariable String name, Principal principal) {
        return read(name, true, principal);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> imageReadError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).build();
    }

    private ResponseEntity<byte[]> read(String name, boolean managed, Principal principal) {
        boolean publicImage = !managed && publicNames.contains(name);
        if (!publicImage) {
            if (principal == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            String url = (managed ? StorageService.PRIVATE_PREFIX : "/uploads/") + name;
            var communities = posts.findByImageUrl(url).stream()
                    .filter(post -> url.equals(post.getImageUrl()) && !Boolean.TRUE.equals(post.getIsDeleted()))
                    .map(post -> post.getCommunity().getId()).distinct().toList();
            if (communities.size() != 1) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            Long callerId = users.findByEmail(principal.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)).getId();
            if (!access.permits(communities.get(0), callerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
        }
        StorageService.Image image = storage.read(name, managed);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.mediaType()))
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", publicImage ? "no-cache" : "private, no-store")
                .body(image.bytes());
    }
}
