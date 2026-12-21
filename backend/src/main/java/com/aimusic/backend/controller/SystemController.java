
package com.aimusic.backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    @GetMapping("/status")
    public Map<String, String> getStatus() {

        return Map.of(
            "name", "AI Music Studio",
            "version", "1.0.0",
            "status", "UP",
            "aiProvider", "Ollama",
            "aiStatus", "NOT_CONNECTED"
        );

    }

    @GetMapping("/info")
    public Map<String, String> getInfo() {

        return Map.of(
            "project", "AI Music Studio",
            "developer", "Jimmy",
            "description", "AI 音樂創作助手",
            "modelProvider", "Ollama"
        );

    }
}
