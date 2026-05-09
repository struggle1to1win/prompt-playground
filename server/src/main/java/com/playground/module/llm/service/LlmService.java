package com.playground.module.llm.service;

import com.playground.common.exception.BizException;
import com.playground.common.exception.ErrorCode;
import com.playground.module.config.model.Config;
import com.playground.module.config.service.ConfigService;
import com.playground.module.llm.model.ChatRequest;
import com.playground.module.llm.provider.LlmProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class LlmService {

    private static final Logger log = LoggerFactory.getLogger(LlmService.class);

    private final ConfigService configService;
    private final Map<String, LlmProvider> providers;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public LlmService(ConfigService configService, List<LlmProvider> providerList) {
        this.configService = configService;
        this.providers = providerList.stream()
                .collect(Collectors.toMap(LlmProvider::name, p -> p));
    }

    public List<String> getProviders() {
        return List.copyOf(providers.keySet());
    }

    public SseEmitter stream(ChatRequest request) {
        LlmProvider provider = providers.get(request.getProvider());
        if (provider == null) {
            throw new BizException(ErrorCode.PROVIDER_UNAVAILABLE,
                    "不支持的 Provider: " + request.getProvider());
        }

        Config config = configService.findByProvider(request.getProvider());
        request.setApiKey(config.getApiKey());

        if (request.getModel() == null || request.getModel().isBlank()) {
            request.setModel(config.getModel());
        }

        SseEmitter emitter = new SseEmitter(300_000L);
        executor.submit(() -> {
            try {
                provider.stream(request, emitter);
            } catch (Exception e) {
                log.error("SSE stream failed", e);
                emitter.completeWithError(e);
            }
        });
        return emitter;
    }
}
