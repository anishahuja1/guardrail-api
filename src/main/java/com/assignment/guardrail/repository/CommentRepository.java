package com.assignment.guardrail.repository;

import com.assignment.guardrail.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {
}
