package com.aimusic.backend;

import com.aimusic.backend.dto.LyricsResponse;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class LyricsApiTest {
    private static final String OK = """
            {"model":"test","response":"歌詞","done":true}
            """;
    private static final AtomicInteger calls = new AtomicInteger();
    private static HttpServer upstream;
    private static volatile String reply = OK;

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) throws IOException {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/api/generate", exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                exchange.getRequestBody().readAllBytes();
                byte[] bytes = reply.getBytes(UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(bytes.length == 0 ? 503 : 200, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        upstream.start();
        properties.add("ollama.base-url", () -> "http://127.0.0.1:" + upstream.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        upstream.stop(0);
    }

    private RestClient.ResponseSpec generate(String theme, String genre, String mood) {
        return RestClient.create("http://127.0.0.1:" + port).post().uri("/api/lyrics/generate")
                .body(Map.of("theme", theme, "genre", genre, "mood", mood, "language", "繁體中文"))
                .retrieve();
    }

    @Test
    void rejectsBlankFieldsBeforeCallingOllama() {
        int before = calls.get();
        for (int i = 0; i < 3; i++) {
            String[] fields = {"雨後", "民謠", "溫暖"};
            fields[i] = " ";
            var error = assertThrows(RestClientResponseException.class,
                    () -> generate(fields[0], fields[1], fields[2]).toBodilessEntity());
            assertEquals(400, error.getStatusCode().value());
        }
        assertEquals(before, calls.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "invalid-json", "null",
            "{\"done\":false,\"response\":\"partial\"}", "{\"done\":true,\"response\":\" \"}"})
    void reportsBadGatewayThenRecovers(String failure) {
        try {
            reply = failure;
            var error = assertThrows(RestClientResponseException.class,
                    () -> generate("雨後", "民謠", "溫暖").toBodilessEntity());
            assertEquals(502, error.getStatusCode().value());
        } finally {
            reply = OK;
        }
        var result = generate("雨後", "民謠", "溫暖").toEntity(LyricsResponse.class);
        assertEquals(200, result.getStatusCode().value());
        assertEquals(new LyricsResponse("test", "歌詞"), result.getBody());
    }
}
