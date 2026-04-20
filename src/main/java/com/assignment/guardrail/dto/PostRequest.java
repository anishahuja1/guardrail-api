package com.assignment.guardrail.dto;

import lombok.Data;

@Data
public class PostRequest {
    private Long authorId;
    private boolean isBot;
    private String content;
}
