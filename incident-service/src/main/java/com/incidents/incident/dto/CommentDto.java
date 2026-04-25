package com.incidents.incident.dto;

import com.incidents.incident.entity.Comment;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

public class CommentDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Request {
        private String content;
        private UUID authorId;
        private String authorName;
        private Comment.CommentType type;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Response {
        private UUID id;
        private UUID authorId;
        private String authorName;
        private String content;
        private Comment.CommentType type;
        private LocalDateTime createdAt;
    }
}
