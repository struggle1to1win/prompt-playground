package com.playground.module.config.repository;

import com.playground.module.config.model.Config;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConfigRepository extends JpaRepository<Config, Long> {

    List<Config> findAllByOrderByCreatedAtDesc();

    Config findByProvider(String provider);
}
