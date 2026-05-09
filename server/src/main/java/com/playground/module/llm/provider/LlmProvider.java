package com.playground.module.llm.provider;

import com.playground.module.llm.model.ChatRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface LlmProvider {

    void stream(ChatRequest request, SseEmitter emitter);

    String name();
}
