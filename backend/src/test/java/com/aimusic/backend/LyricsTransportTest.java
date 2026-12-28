package com.aimusic.backend;

import com.aimusic.backend.client.OllamaClient;
import com.aimusic.backend.controller.LyricsController;
import com.aimusic.backend.dto.LyricsRequest;
import com.aimusic.backend.prompt.LyricsPromptBuilder;
import com.aimusic.backend.service.LyricsService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class LyricsTransportTest {
    private static final LyricsRequest REQUEST = new LyricsRequest("雨後", "民謠", "溫暖", "繁體中文");

    @Test
    void recoversOnSameClientAfterConnectionFailureAndReadTimeout() throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var address = server.getAddress();
        server.start();
        server.stop(0);

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofMillis(500));
        var rest = RestClient.builder().baseUrl("http://127.0.0.1:" + address.getPort())
                .requestFactory(factory).build();
        var service = new LyricsService(new OllamaClient(rest, "test"), new LyricsPromptBuilder());
        var controller = new LyricsController(service);
        var offline = assertThrows(ResponseStatusException.class, () -> controller.generate(REQUEST));
        assertEquals(502, offline.getStatusCode().value());
        assertTrue(offline.getMostSpecificCause() instanceof IOException);

        var slow = new AtomicBoolean();
        var release = new CountDownLatch(1);
        var upstream = HttpServer.create(address, 0);
        upstream.createContext("/api/generate", exchange -> {
            try (exchange) {
                exchange.getRequestBody().readAllBytes();
                if (slow.get()) {
                    try {
                        release.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                    return;
                }
                byte[] body = "{\"model\":\"test\",\"done\":true,\"response\":\"recovered\"}".getBytes(UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        upstream.start();
        try {
            assertEquals("recovered", controller.generate(REQUEST).getBody().lyrics());
            slow.set(true);
            var timeout = assertThrows(ResponseStatusException.class, () -> controller.generate(REQUEST));
            assertEquals(502, timeout.getStatusCode().value());
            assertInstanceOf(SocketTimeoutException.class, timeout.getMostSpecificCause());
            slow.set(false);
            release.countDown();
            assertEquals("recovered", controller.generate(REQUEST).getBody().lyrics());
        } finally {
            release.countDown();
            upstream.stop(0);
        }
    }
}
