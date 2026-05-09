package com.playground.module.prompt.repository;

import com.playground.module.prompt.model.Prompt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PromptRepository extends JpaRepository<Prompt, Long> {

    List<Prompt> findAllByOrderByUpdatedAtDesc();
}
