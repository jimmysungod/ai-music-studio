package com.aimusic.backend.controller;

import com.aimusic.backend.dto.MelodyApiError;
import com.aimusic.backend.dto.MelodyRequest;
import com.aimusic.backend.service.MelodyGenerationException;
import com.aimusic.backend.service.MelodyGenerationService;
import com.aimusic.backend.validation.MelodyParser;
import com.aimusic.backend.validation.InvalidMelodyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public final class MelodyController {
    private final MelodyParser parser;
    private final MelodyGenerationService service;

    public MelodyController(MelodyParser parser, MelodyGenerationService service) {
        this.parser = parser;
        this.service = service;
    }

    @PostMapping(path = "/api/melodies/generate", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> generate(@RequestBody(required = false) String body) {
        // Keep duplicate keys visible to the strict parser.
        MelodyRequest request;
        try {
            request = parser.parseRequest(body);
        } catch (InvalidMelodyException e) {
            return ResponseEntity.badRequest().body(MelodyApiError.from(e.diagnostic()));
        }

        try {
            return ResponseEntity.ok(service.generate(request));
        } catch (InvalidMelodyException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(MelodyApiError.from(e.diagnostic()));
        } catch (MelodyGenerationException e) {
            var status = switch (e.reason()) {
                case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
                case TRUNCATED, INVALID_RESPONSE, UPSTREAM_FAILURE -> HttpStatus.BAD_GATEWAY;
            };
            return ResponseEntity.status(status).body(new MelodyApiError(e.reason().name(), "", null, null));
        }
    }
}
