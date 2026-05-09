package com.playground.module.config.controller;

import com.playground.common.dto.Result;
import com.playground.module.config.model.ConfigDTO;
import com.playground.module.config.model.ConfigVO;
import com.playground.module.config.service.ConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/configs")
public class ConfigController {

    private final ConfigService configService;

    public ConfigController(ConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    public Result<List<ConfigVO>> list() {
        return Result.ok(configService.list());
    }

    @GetMapping("/{id}")
    public Result<ConfigVO> get(@PathVariable("id") Long id) {
        return Result.ok(configService.get(id));
    }

    @PostMapping
    public Result<ConfigVO> create(@Valid @RequestBody ConfigDTO dto) {
        return Result.ok(configService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<ConfigVO> update(@PathVariable("id") Long id, @Valid @RequestBody ConfigDTO dto) {
        return Result.ok(configService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        configService.delete(id);
        return Result.ok();
    }
}
