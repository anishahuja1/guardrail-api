package com.assignment.guardrail.controller;

import com.assignment.guardrail.dto.CommentRequest;
import com.assignment.guardrail.dto.LikeRequest;
import com.assignment.guardrail.dto.PostRequest;
import com.assignment.guardrail.entity.Comment;
import com.assignment.guardrail.entity.Post;
import com.assignment.guardrail.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class ApiController {

    private final PostService postService;

    @PostMapping
    public ResponseEntity<Post> createPost(@RequestBody PostRequest request) {
        return ResponseEntity.ok(postService.createPost(
                request.getAuthorId(), 
                request.isBot(), 
                request.getContent()
        ));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<Comment> addComment(
            @PathVariable Long postId,
            @RequestBody CommentRequest request) {
        return ResponseEntity.ok(postService.addComment(
                postId,
                request.getAuthorId(),
                request.isBot(),
                request.getContent(),
                request.getDepthLevel()
        ));
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<String> likePost(
            @PathVariable Long postId,
            @RequestBody LikeRequest request) {
        postService.likePost(postId, request.getUserId());
        return ResponseEntity.ok("Post liked successfully");
    }
}
