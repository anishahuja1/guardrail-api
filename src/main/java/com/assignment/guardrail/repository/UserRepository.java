package com.assignment.guardrail.repository;

import com.assignment.guardrail.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}
