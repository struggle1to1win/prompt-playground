package com.playground.module.llm.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.playground.common.exception.BizException;
import com.playground.common.exception.ErrorCode;
import com.playground.module.llm.model.ChatRequest;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiProvider.class);
    private static final String API_URL = "https://api.openai.com/v1/chat/completions";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiProvider(OkHttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public void stream(ChatRequest request, SseEmitter emitter) {
        try {
            String json = buildRequestBody(request);
            Request httpRequest = new Request.Builder()
                    .url(API_URL)
                    .header("Authorization", "Bearer " + request.getApiKey())
                    .post(RequestBody.create(json, JSON))
                    .build();

            Response response = httpClient.newCall(httpRequest).execute();
            if (!response.isSuccessful()) {
                String body = response.body() != null ? response.body().string() : "";
                log.error("OpenAI API error: {} {}", response.code(), body);
                emitter.completeWithError(new BizException(ErrorCode.PROVIDER_RESPONSE_ERROR,
                        "OpenAI 返回 " + response.code()));
                return;
            }

            readStream(response, emitter);

        } catch (IOException e) {
            log.error("OpenAI request failed", e);
            emitter.completeWithError(new BizException(ErrorCode.PROVIDER_TIMEOUT, "OpenAI 请求超时"));
        }
    }

    private String buildRequestBody(ChatRequest request) throws IOException {
        List<Map<String, String>> messages = new ArrayList<>();

        String systemPrompt = request.getSystemPrompt();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            Map<String, String> sysMsg = new HashMap<>();
            sysMsg.put("role", "system");
            sysMsg.put("content", systemPrompt);
            messages.add(sysMsg);
        }

        // Insert conversation history as context
        List<Map<String, String>> history = request.getHistory();
        if (history != null) {
            for (Map<String, String> msg : history) {
                messages.add(msg);
            }
        }

        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", request.getUserPrompt() != null ? request.getUserPrompt() : "");
        messages.add(userMsg);

        Map<String, Object> body = new HashMap<>();
        body.put("model", request.getModel());
        body.put("messages", messages);
        body.put("temperature", request.getTemperature());
        body.put("top_p", request.getTopP());
        body.put("max_tokens", request.getMaxTokens());
        body.put("stream", true);
        body.put("stream_options", Map.of("include_usage", true));

        return objectMapper.writeValueAsString(body);
    }

    private void readStream(Response response, SseEmitter emitter) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()), 256);
        String line;
        try {
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                if (!line.startsWith("data:")) continue;

                String data = line.substring(5).trim();
                if ("[DONE]".equals(data)) {
                    break;
                }

                try {
                    Map<String, Object> chunk = objectMapper.readValue(data, Map.class);
                    List<Map<String, Object>> choices = (List<Map<String, Object>>) chunk.get("choices");
                    if (choices != null && !choices.isEmpty()) {
                        Map<String, Object> delta = (Map<String, Object>) choices.get(0).get("delta");
                        if (delta != null && delta.get("content") != null) {
                            String content = (String) delta.get("content");
                            Map<String, Object> event = new HashMap<>();
                            event.put("content", content);
                            emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(event)));
                        }
                    }

                    Map<String, Object> usage = (Map<String, Object>) chunk.get("usage");
                    if (usage != null) {
                        Map<String, Object> event = new HashMap<>();
                        event.put("usage", Map.of(
                                "promptTokens", usage.getOrDefault("prompt_tokens", 0),
                                "completionTokens", usage.getOrDefault("completion_tokens", 0)
                        ));
                        emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(event)));
                    }
                } catch (IOException e) {
                    log.debug("Skip unparseable chunk: {}", data);
                }
            }
            emitter.complete();
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }
}
