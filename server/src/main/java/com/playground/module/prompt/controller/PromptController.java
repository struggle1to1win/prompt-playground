package com.playground.module.prompt.controller;

import com.playground.common.dto.Result;
import com.playground.module.prompt.model.PromptDTO;
import com.playground.module.prompt.model.PromptVO;
import com.playground.module.prompt.service.PromptService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/prompts")
public class PromptController {

    private final PromptService promptService;

    public PromptController(PromptService promptService) {
        this.promptService = promptService;
    }

    @GetMapping
    public Result<List<PromptVO>> list() {
        return Result.ok(promptService.list());
    }

    @GetMapping("/{id}")
    public Result<PromptVO> get(@PathVariable("id") Long id) {
        return Result.ok(promptService.get(id));
    }

    @PostMapping
    public Result<PromptVO> create(@Valid @RequestBody PromptDTO dto) {
        return Result.ok(promptService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<PromptVO> update(@PathVariable("id") Long id, @Valid @RequestBody PromptDTO dto) {
        return Result.ok(promptService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        promptService.delete(id);
        return Result.ok();
    }

    @PostMapping("/auto-save")
    public Result<PromptVO> autoSave(@RequestParam(name = "id", required = false) Long id,
                                     @Valid @RequestBody PromptDTO dto) {
        return Result.ok(promptService.autoSave(id, dto));
    }
}
