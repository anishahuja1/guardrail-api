package com.assignment.guardrail.service;

import com.assignment.guardrail.entity.Bot;
import com.assignment.guardrail.entity.Comment;
import com.assignment.guardrail.entity.Post;
import com.assignment.guardrail.entity.User;
import com.assignment.guardrail.repository.BotRepository;
import com.assignment.guardrail.repository.CommentRepository;
import com.assignment.guardrail.repository.PostRepository;
import com.assignment.guardrail.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final RedisService redisService;

    @Transactional
    public Post createPost(Long authorId, boolean isBot, String content) {
        Post post = Post.builder()
                .authorId(authorId)
                .isAuthorBot(isBot)
                .content(content)
                .build();
        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, Long authorId, boolean isBot, String content, int depthLevel) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        // Guardrail: Vertical Cap
        if (depthLevel > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment thread too deep (Max 20)");
        }

        if (isBot) {
            // Guardrail: Horizontal Cap (Atomic check in Redis)
            if (!redisService.incrementBotCountAndCheckCap(postId, 100)) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Horizontal Cap Exceeded: Max 100 bot replies");
            }

            // Guardrail: Cooldown Cap (Bot cannot interact with specific Human more than once per 10 mins)
            // Note: If the author of the POST or a parent comment is Human.
            // Requirement says: "A specific Bot cannot interact with a specific Human more than once per 10 minutes."
            // I'll assume "interact" means replying to a post/comment owned by that human.
            if (!post.isAuthorBot()) {
                Long humanOwnerId = post.getAuthorId();
                if (redisService.isBotInCooldown(authorId, humanOwnerId)) {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Bot is in cooldown for this user");
                }
                redisService.setBotCooldown(authorId, humanOwnerId, Duration.ofMinutes(10));
                
                // Virality Score: Bot Reply = +1
                redisService.incrementViralityScore(postId, 1);
                
                // Notification Engine
                handleNotification(humanOwnerId, "Bot " + authorId + " replied to your post");
            }
        } else {
            // Virality Score: Human Comment = +50
            redisService.incrementViralityScore(postId, 50);
        }

        Comment comment = Comment.builder()
                .post(post)
                .authorId(authorId)
                .isAuthorBot(isBot)
                .content(content)
                .depthLevel(depthLevel)
                .build();

        return commentRepository.save(comment);
    }

    @Transactional
    public void likePost(Long postId, Long userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        // Assume likes are from Humans for simplicity (as per prompt "Human Like = +20")
        redisService.incrementViralityScore(postId, 20);
        
        // Notification Engine
        if (!post.isAuthorBot()) {
            handleNotification(post.getAuthorId(), "User " + userId + " liked your post");
        }
    }

    private void handleNotification(Long userId, String message) {
        if (redisService.canSendNotification(userId)) {
            log.info("Push Notification Sent to User {}: {}", userId, message);
            redisService.setNotificationCooldown(userId, Duration.ofMinutes(15));
        } else {
            log.debug("User {} throttled, buffering notification", userId);
            redisService.addPendingNotification(userId, message);
        }
    }
}
