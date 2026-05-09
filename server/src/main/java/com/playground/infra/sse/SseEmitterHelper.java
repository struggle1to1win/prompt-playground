package com.playground.infra.sse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

public class SseEmitterHelper {

    private static final Logger log = LoggerFactory.getLogger(SseEmitterHelper.class);
    private static final long TIMEOUT = 300_000L;

    private SseEmitterHelper() {
    }

    public static SseEmitter create() {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        emitter.onCompletion(() -> log.debug("SSE completed"));
        emitter.onTimeout(() -> log.warn("SSE timed out after {}ms", TIMEOUT));
        emitter.onError(e -> log.error("SSE error", e));
        return emitter;
    }

    public static void send(SseEmitter emitter, String data) {
        try {
            emitter.send(SseEmitter.event().data(data));
        } catch (IOException e) {
            log.debug("SSE send failed, client disconnected");
            emitter.completeWithError(e);
        }
    }
}
