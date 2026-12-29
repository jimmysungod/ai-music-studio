package com.aimusic.backend.validation;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StrictMusicJsonTest {
    @Test
    void distinguishesRootErrorFromSuccessAndEscapesEachPointerSegmentOnce() {
        var json = StrictMusicJson.MAPPER;
        var schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(json.readTree("""
                        {"type":"object","properties":{"a~/b":{"type":"array","items":{
                          "type":"object","properties":{"~1/":{"type":"integer"}}}}}}
                        """));
        assertEquals("", StrictMusicJson.firstInvalidPath(schema, json.readTree("[]")));
        var invalid = json.readTree("""
                {"a~/b":[{"~1/":1},{"~1/":"wrong"}]}
                """);
        var pointer = StrictMusicJson.firstInvalidPath(schema, invalid);
        assertEquals("/a~0~1b/1/~01~1", pointer);
        assertEquals("wrong", invalid.at(pointer).asString());
        assertNull(StrictMusicJson.firstInvalidPath(schema, json.readTree("{\"a~/b\":[{\"~1/\":1}]}")));
    }
}
