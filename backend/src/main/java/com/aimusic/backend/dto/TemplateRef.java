package com.aimusic.backend.dto;

public record TemplateRef(String id, String version) {
    public TemplateRef {
        if (id == null || !id.matches("[a-zA-Z0-9-]+")) {
            throw new IllegalArgumentException("模板識別碼無效");
        }
        if (version == null || !version.matches("(0|[1-9][0-9]*)([.](0|[1-9][0-9]*)){2}")) {
            throw new IllegalArgumentException("模板版本須為主版號.次版號.修訂號");
        }
    }
}
