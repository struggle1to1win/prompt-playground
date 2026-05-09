package com.playground.module.compare.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.playground.common.exception.BizException;
import com.playground.common.exception.ErrorCode;
import com.playground.module.compare.model.CompareRequest;
import com.playground.module.compare.model.CompareRequest.CompareVariant;
import com.playground.module.config.model.Config;
import com.playground.module.config.service.ConfigService;
import com.playground.module.llm.model.ChatRequest;
import com.playground.module.llm.provider.LlmProvider;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class CompareService {

    private static final Logger log = LoggerFactory.getLogger(CompareService.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String OPENAI_COMPATIBLE = "openai_compatible";
    private static final String CLAUDE = "claude";

    private final Map<String, LlmProvider> providers;
    private final ConfigService configService;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public CompareService(List<LlmProvider> providerList,
                          ConfigService configService,
                          OkHttpClient httpClient,
                          ObjectMapper objectMapper) {
        this.providers = new HashMap<>();
        for (LlmProvider p : providerList) {
            this.providers.put(p.name(), p);
        }
        this.configService = configService;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public SseEmitter compare(CompareRequest request) {
        SseEmitter emitter = new SseEmitter(300_000L);

        List<CompareVariant> variants = request.getVariants();
        int taskCount;
        if (variants != null && !variants.isEmpty()) {
            taskCount = variants.size();
        } else {
            taskCount = request.getProviders().size();
        }

        CountDownLatch latch = new CountDownLatch(taskCount);

        if (variants != null && !variants.isEmpty()) {
            for (CompareVariant variant : variants) {
                submitVariant(emitter, variant, request, latch);
            }
        } else {
            for (String providerName : request.getProviders()) {
                submitProvider(emitter, request, providerName, latch);
            }
        }

        // Close the SSE stream once all tasks complete
        executor.submit(() -> {
            try {
                latch.await(300, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                }
            }
        });

        emitter.onCompletion(() -> log.debug("Compare SSE completed"));
        emitter.onTimeout(() -> log.warn("Compare SSE timed out"));
        emitter.onError(e -> log.debug("Compare SSE error: {}", e.getMessage()));

        return emitter;
    }

    private void submitProvider(SseEmitter emitter, CompareRequest request, String providerName, CountDownLatch latch) {
        LlmProvider provider = providers.get(providerName);
        if (provider == null) {
            sendError(emitter, providerName, "不支持的 Provider: " + providerName);
            latch.countDown();
            return;
        }

        Config config;
        try {
            config = configService.findByProvider(providerName);
        } catch (BizException e) {
            sendError(emitter, providerName, e.getMessage());
            latch.countDown();
            return;
        }

        ChatRequest chatRequest = buildChatRequest(request, config);

        executor.submit(() -> {
            try {
                streamRequest(emitter, providerName, chatRequest, config);
                sendDone(emitter, providerName);
            } catch (Exception e) {
                log.error("Compare error for {}: {}", providerName, e.getMessage());
                sendError(emitter, providerName, e.getMessage());
            } finally {
                latch.countDown();
            }
        });
    }

    private void submitVariant(SseEmitter emitter, CompareVariant variant, CompareRequest request, CountDownLatch latch) {
        String key = variant.getKey();
        String providerName = variant.getProvider();

        LlmProvider provider = providers.get(providerName);
        if (provider == null) {
            sendError(emitter, key, "不支持的 Provider: " + providerName);
            latch.countDown();
            return;
        }

        Config config;
        try {
            config = configService.findByProvider(providerName);
        } catch (BizException e) {
            sendError(emitter, key, e.getMessage());
            latch.countDown();
            return;
        }

        ChatRequest chatRequest = new ChatRequest();
        chatRequest.setTemperature(request.getTemperature());
        chatRequest.setTopP(request.getTopP());
        chatRequest.setMaxTokens(request.getMaxTokens());
        chatRequest.setApiKey(config.getApiKey());
        chatRequest.setModel(config.getModel());
        chatRequest.setSystemPrompt(
            variant.getSystemPrompt() != null ? variant.getSystemPrompt() : request.getSystemPrompt());
        chatRequest.setUserPrompt(
            variant.getUserPrompt() != null ? variant.getUserPrompt() : (request.getUserPrompt() != null ? request.getUserPrompt() : ""));
        chatRequest.setHistory(variant.getHistory());

        executor.submit(() -> {
            try {
                streamRequest(emitter, key, chatRequest, config);
                sendDone(emitter, key);
            } catch (Exception e) {
                log.error("Compare variant error for {}: {}", key, e.getMessage());
                sendError(emitter, key, e.getMessage());
            } finally {
                latch.countDown();
            }
        });
    }

    private void streamRequest(SseEmitter emitter, String id, ChatRequest request, Config config) throws IOException {
        if ("claude".equals(config.getProvider())) {
            streamClaude(emitter, id, request, config);
        } else {
            streamOpenAiCompatible(emitter, id, request, config);
        }
    }

    private ChatRequest buildChatRequest(CompareRequest request, Config config) {
        ChatRequest chatRequest = new ChatRequest();
        chatRequest.setTemperature(request.getTemperature());
        chatRequest.setTopP(request.getTopP());
        chatRequest.setMaxTokens(request.getMaxTokens());
        chatRequest.setApiKey(config.getApiKey());
        chatRequest.setModel(config.getModel());

        // Use per-provider prompt if available, otherwise fall back to shared
        String provider = config.getProvider();
        String sys = request.getSystemPrompts() != null ? request.getSystemPrompts().get(provider) : null;
        chatRequest.setSystemPrompt(sys != null ? sys : request.getSystemPrompt());

        String usr = request.getUserPrompts() != null ? request.getUserPrompts().get(provider) : null;
        chatRequest.setUserPrompt(usr != null ? usr : request.getUserPrompt());

        chatRequest.setHistory(request.getHistory());

        return chatRequest;
    }

    private void streamOpenAiCompatible(SseEmitter emitter, String providerName,
                                        ChatRequest request, Config config) throws IOException {
        String apiUrl = getApiUrl(config.getProvider());
        String requestBody = buildOpenAiRequestBody(request);

        Request httpRequest = new Request.Builder()
                .url(apiUrl)
                .header("Authorization", "Bearer " + request.getApiKey())
                .post(RequestBody.create(requestBody, JSON))
                .build();

        Response response = httpClient.newCall(httpRequest).execute();
        if (!response.isSuccessful()) {
            String body = response.body() != null ? response.body().string() : "";
            throw new BizException(ErrorCode.PROVIDER_RESPONSE_ERROR,
                    providerName + " 返回 " + response.code() + ": " + body);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()), 256);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty()) continue;
            if (!line.startsWith("data:")) continue;

            String data = line.substring(5).trim();
            if ("[DONE]".equals(data)) break;

            try {
                Map<String, Object> chunk = objectMapper.readValue(data, Map.class);
                List<Map<String, Object>> choices = (List<Map<String, Object>>) chunk.get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map<String, Object> delta = (Map<String, Object>) choices.get(0).get("delta");
                    if (delta != null && delta.get("content") != null) {
                        sendContent(emitter, providerName, (String) delta.get("content"));
                    }
                }

                Map<String, Object> usage = (Map<String, Object>) chunk.get("usage");
                if (usage != null) {
                    sendUsage(emitter, providerName,
                            toInt(usage.get("prompt_tokens")),
                            toInt(usage.get("completion_tokens")));
                }
            } catch (IOException e) {
                log.debug("Skip unparseable chunk: {}", data);
            }
        }
    }

    private void streamClaude(SseEmitter emitter, String providerName,
                              ChatRequest request, Config config) throws IOException {
        String requestBody = buildClaudeRequestBody(request);

        Request httpRequest = new Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .header("x-api-key", request.getApiKey())
                .header("anthropic-version", "2023-06-01")
                .post(RequestBody.create(requestBody, JSON))
                .build();

        Response response = httpClient.newCall(httpRequest).execute();
        if (!response.isSuccessful()) {
            String body = response.body() != null ? response.body().string() : "";
            throw new BizException(ErrorCode.PROVIDER_RESPONSE_ERROR,
                    providerName + " 返回 " + response.code() + ": " + body);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()), 256);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty()) continue;

            if (line.startsWith("data:")) {
                String data = line.substring(5).trim();
                if (data.isEmpty()) continue;

                try {
                    Map<String, Object> json = objectMapper.readValue(data, Map.class);
                    String type = (String) json.get("type");

                    if ("content_block_delta".equals(type)) {
                        Map<String, Object> delta = (Map<String, Object>) json.get("delta");
                        if (delta != null && "text_delta".equals(delta.get("type"))) {
                            String text = (String) delta.get("text");
                            if (text != null && !text.isEmpty()) {
                                sendContent(emitter, providerName, text);
                            }
                        }
                    } else if ("message_delta".equals(type)) {
                        Map<String, Object> usage = (Map<String, Object>) json.get("usage");
                        if (usage != null) {
                            sendUsage(emitter, providerName,
                                    toInt(usage.get("input_tokens")),
                                    toInt(usage.get("output_tokens")));
                        }
                    }
                } catch (IOException e) {
                    log.debug("Skip unparseable chunk: {}", data);
                }
            }
        }
    }

    private String buildOpenAiRequestBody(ChatRequest request) throws IOException {
        List<Map<String, String>> messages = new ArrayList<>();
        String systemPrompt = request.getSystemPrompt();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }

        // Insert conversation history as context
        List<Map<String, String>> history = request.getHistory();
        if (history != null) {
            messages.addAll(history);
        }

        messages.add(Map.of("role", "user", "content",
                request.getUserPrompt() != null ? request.getUserPrompt() : ""));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.getModel());
        body.put("messages", messages);
        body.put("temperature", request.getTemperature());
        body.put("top_p", request.getTopP());
        body.put("max_tokens", request.getMaxTokens());
        body.put("stream", true);
        body.put("stream_options", Map.of("include_usage", true));

        return objectMapper.writeValueAsString(body);
    }

    private String buildClaudeRequestBody(ChatRequest request) throws IOException {
        List<Map<String, String>> messages = new ArrayList<>();

        // Insert conversation history as context
        List<Map<String, String>> history = request.getHistory();
        if (history != null) {
            messages.addAll(history);
        }

        messages.add(Map.of("role", "user", "content",
                request.getUserPrompt() != null ? request.getUserPrompt() : ""));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.getModel());
        body.put("max_tokens", request.getMaxTokens());

        String systemPrompt = request.getSystemPrompt();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            body.put("system", systemPrompt);
        }

        body.put("messages", messages);
        body.put("temperature", request.getTemperature());
        body.put("top_p", request.getTopP());
        body.put("stream", true);

        return objectMapper.writeValueAsString(body);
    }

    private String getApiUrl(String provider) {
        return switch (provider) {
            case "openai" -> "https://api.openai.com/v1/chat/completions";
            case "deepseek" -> "https://api.deepseek.com/chat/completions";
            case "qwen" -> "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
            case "ernie" -> "https://qianfan.baidubce.com/v2/chat/completions";
            case "zhipu" -> "https://open.bigmodel.cn/api/paas/v4/chat/completions";
            case "kimi" -> "https://api.moonshot.cn/v1/chat/completions";
            case "minimax" -> "https://api.minimax.chat/v1/text/chatcompletion_v2";
            default -> throw new BizException(ErrorCode.PROVIDER_UNAVAILABLE, "不支持的 Provider: " + provider);
        };
    }

    private void sendContent(SseEmitter emitter, String provider, String content) {
        try {
            emitter.send(SseEmitter.event().data(
                    objectMapper.writeValueAsString(Map.of("provider", provider, "content", content))));
        } catch (IOException e) {
            log.debug("SSE send failed for {}: {}", provider, e.getMessage());
        }
    }

    private void sendUsage(SseEmitter emitter, String provider, int promptTokens, int completionTokens) {
        try {
            emitter.send(SseEmitter.event().data(
                    objectMapper.writeValueAsString(Map.of(
                            "provider", provider,
                            "usage", Map.of("promptTokens", promptTokens, "completionTokens", completionTokens)))));
        } catch (IOException e) {
            log.debug("SSE send failed for {}: {}", provider, e.getMessage());
        }
    }

    private void sendDone(SseEmitter emitter, String provider) {
        try {
            emitter.send(SseEmitter.event().data(
                    objectMapper.writeValueAsString(Map.of("provider", provider, "done", true))));
        } catch (IOException e) {
            log.debug("SSE send failed for {}: {}", provider, e.getMessage());
        }
    }

    private void sendError(SseEmitter emitter, String provider, String message) {
        try {
            emitter.send(SseEmitter.event().data(
                    objectMapper.writeValueAsString(Map.of("provider", provider, "error", message))));
        } catch (IOException e) {
            log.debug("SSE send failed for {}: {}", provider, e.getMessage());
        }
    }

    private int toInt(Object value) {
        if (value instanceof Number n) return n.intValue();
        return 0;
    }
}
