package com.aimusic.backend.dto;

import com.aimusic.backend.music.Tempo;

public record AbcScoreRequest(String requestJson, String melodyJson, Tempo tempo) {}
