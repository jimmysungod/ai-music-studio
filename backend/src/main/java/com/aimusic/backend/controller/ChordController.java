package com.aimusic.backend.controller;

import com.aimusic.backend.dto.ChordApiError;
import com.aimusic.backend.dto.ChordRequest;
import com.aimusic.backend.service.ChordGenerationException;
import com.aimusic.backend.service.ChordGenerationService;
import com.aimusic.backend.validation.ChordProgressionParser;
import com.aimusic.backend.validation.InvalidChordException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public final class ChordController {
    private final ChordProgressionParser parser;
    private final ChordGenerationService service;

    public ChordController(ChordProgressionParser parser, ChordGenerationService service) {
        this.parser = parser;
        this.service = service;
    }

    @PostMapping(path = "/api/chords/generate", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> generate(@RequestBody(required = false) String body) {
        // Keep duplicate keys visible to the strict parser.
        ChordRequest request;
        try {
            request = parser.parseRequest(body);
        } catch (InvalidChordException e) {
            return ResponseEntity.badRequest().body(ChordApiError.from(e.diagnostic()));
        }

        try {
            return ResponseEntity.ok(service.generate(request));
        } catch (InvalidChordException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(ChordApiError.from(e.diagnostic()));
        } catch (ChordGenerationException e) {
            var status = switch (e.reason()) {
                case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
                case TRUNCATED, INVALID_RESPONSE, UPSTREAM_FAILURE -> HttpStatus.BAD_GATEWAY;
            };
            return ResponseEntity.status(status).body(new ChordApiError(e.reason().name(), "", null, null));
        }
    }
}
