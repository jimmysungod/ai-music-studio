package com.aimusic.backend.validation.core;

public sealed interface ValidationResult<T> permits Accepted, Rejected {}
