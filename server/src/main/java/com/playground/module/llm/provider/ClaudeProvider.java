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
import java.util.*;

@Component
public class ClaudeProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(ClaudeProvider.class);
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String API_VERSION = "2023-06-01";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ClaudeProvider(OkHttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return "claude";
    }

    @Override
    public void stream(ChatRequest request, SseEmitter emitter) {
        try {
            String json = buildRequestBody(request);
            Request httpRequest = new Request.Builder()
                    .url(API_URL)
                    .header("x-api-key", request.getApiKey())
                    .header("anthropic-version", API_VERSION)
                    .post(RequestBody.create(json, JSON))
                    .build();

            Response response = httpClient.newCall(httpRequest).execute();
            if (!response.isSuccessful()) {
                String body = response.body() != null ? response.body().string() : "";
                log.error("Claude API error: {} {}", response.code(), body);
                emitter.completeWithError(new BizException(ErrorCode.PROVIDER_RESPONSE_ERROR,
                        "Claude 返回 " + response.code()));
                return;
            }

            readStream(response, emitter);

        } catch (IOException e) {
            log.error("Claude request failed", e);
            emitter.completeWithError(new BizException(ErrorCode.PROVIDER_TIMEOUT, "Claude 请求超时"));
        }
    }

    @SuppressWarnings("unchecked")
    private String buildRequestBody(ChatRequest request) throws IOException {
        List<Map<String, String>> messages = new ArrayList<>();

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

    @SuppressWarnings("unchecked")
    private void readStream(Response response, SseEmitter emitter) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()), 256);
        String line;
        String currentEvent = "";

        try {
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;

                if (line.startsWith("event:")) {
                    currentEvent = line.substring(6).trim();
                } else if (line.startsWith("data:")) {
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
                                    Map<String, Object> event = new HashMap<>();
                                    event.put("content", text);
                                    emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(event)));
                                }
                            }
                        } else if ("message_delta".equals(type)) {
                            Map<String, Object> usage = (Map<String, Object>) json.get("usage");
                            if (usage != null) {
                                Map<String, Object> event = new HashMap<>();
                                event.put("usage", Map.of(
                                        "promptTokens", usage.getOrDefault("input_tokens", 0),
                                        "completionTokens", usage.getOrDefault("output_tokens", 0)
                                ));
                                emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(event)));
                            }
                        } else if ("message_stop".equals(type)) {
                            break;
                        }
                    } catch (IOException e) {
                        log.debug("Skip unparseable chunk: {}", data);
                    }
                }
            }
            emitter.complete();
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }
}
