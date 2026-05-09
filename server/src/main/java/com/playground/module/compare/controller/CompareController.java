package com.playground.module.compare.controller;

import com.playground.module.compare.model.CompareRequest;
import com.playground.module.compare.service.CompareService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1")
public class CompareController {

    private final CompareService compareService;

    public CompareController(CompareService compareService) {
        this.compareService = compareService;
    }

    @PostMapping(value = "/compare", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter compare(@Valid @RequestBody CompareRequest request) {
        return compareService.compare(request);
    }
}
