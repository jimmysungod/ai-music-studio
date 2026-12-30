package com.aimusic.backend.controller;

import com.aimusic.backend.abc.AbcConversionException;
import com.aimusic.backend.dto.AbcScoreError;
import com.aimusic.backend.service.AbcScoreService;
import com.aimusic.backend.validation.AbcScoreRequestParser;
import com.aimusic.backend.validation.InvalidAbcScoreException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public final class AbcScoreController {
    private final AbcScoreRequestParser parser;
    private final AbcScoreService service;

    public AbcScoreController(AbcScoreRequestParser parser, AbcScoreService service) {
        this.parser = parser;
        this.service = service;
    }

    @PostMapping(path = "/api/scores/abc", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> convert(@RequestBody(required = false) String body) {
        try {
            return ResponseEntity.ok(service.convert(parser.parse(body)));
        } catch (InvalidAbcScoreException e) {
            return ResponseEntity.badRequest().body(e.error());
        } catch (AbcConversionException e) {
            if (e.code() == AbcConversionException.Code.UNSUPPORTED_KEY_SIGNATURE) {
                return ResponseEntity.status(422).body(new AbcScoreError(e.code().name(), "/request" + e.path()));
            }
            return failed();
        } catch (RuntimeException e) {
            return failed();
        }
    }

    private ResponseEntity<AbcScoreError> failed() {
        return ResponseEntity.internalServerError().body(new AbcScoreError("CONVERSION_FAILED", ""));
    }
}
