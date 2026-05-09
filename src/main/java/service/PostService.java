package com.grid07.social_api.service;

import com.grid07.social_api.model.Comment;
import com.grid07.social_api.model.Post;
import com.grid07.social_api.repository.CommentRepository;
import com.grid07.social_api.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final NotificationService notificationService;

    // Create a new post
    public Post createPost(Post post) {
        return postRepository.save(post);
    }

    // Like a post - adds 20 virality points
    public void likePost(Long postId) {
        String key = "post:" + postId + ":virality_score";
        redisTemplate.opsForValue().increment(key, 20);
    }

    // Add a comment with all Redis guardrails
    public Comment addComment(Long postId, Comment comment) {

        // Guardrail 1 - Horizontal Cap (max 100 bot replies)
        if (comment.getAuthorType().equals("BOT")) {
            String botCountKey = "post:" + postId + ":bot_count";
            Long botCount = redisTemplate.opsForValue().increment(botCountKey);
            if (botCount > 100) {
                redisTemplate.opsForValue().decrement(botCountKey);
                throw new RuntimeException("TOO_MANY_REQUESTS");
            }

            // Guardrail 2 - Vertical Cap (max 20 depth levels)
            if (comment.getDepthLevel() > 20) {
                throw new RuntimeException("TOO_MANY_REQUESTS");
            }

            // Guardrail 3 - Cooldown Cap (bot cannot reply to same human twice in 10 mins)
            String cooldownKey = "cooldown:bot_" + comment.getAuthorId() + ":human_" + postId;
            Boolean exists = redisTemplate.hasKey(cooldownKey);
            if (Boolean.TRUE.equals(exists)) {
                throw new RuntimeException("TOO_MANY_REQUESTS");
            }
            redisTemplate.opsForValue().set(cooldownKey, "1", 10, TimeUnit.MINUTES);

            // Add +1 virality for bot reply
            redisTemplate.opsForValue().increment("post:" + postId + ":virality_score", 1);

            // Trigger notification
            notificationService.handleBotNotification(postId, "Bot_" + comment.getAuthorId());

        } else {
            // Human comment = +50 virality
            redisTemplate.opsForValue().increment("post:" + postId + ":virality_score", 50);
        }

        comment.setPostId(postId);
        return commentRepository.save(comment);
    }
}


