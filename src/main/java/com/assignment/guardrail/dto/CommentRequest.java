package com.assignment.guardrail.dto;

import lombok.Data;

@Data
public class CommentRequest {
    private Long authorId;
    private boolean isBot;
    private String content;
    private int depthLevel;
}
