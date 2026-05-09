package com.playground.module.llm.controller;

import com.playground.common.dto.Result;
import com.playground.module.llm.model.ChatRequest;
import com.playground.module.llm.service.LlmService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class LlmController {

    private final LlmService llmService;

    public LlmController(LlmService llmService) {
        this.llmService = llmService;
    }

    @GetMapping("/providers")
    public Result<List<String>> providers() {
        return Result.ok(llmService.getProviders());
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody ChatRequest request) {
        return llmService.stream(request);
    }
}
