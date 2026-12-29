package com.aimusic.backend.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;

public record Melody(List<Bar> measures) {
    public Melody {
        measures = List.copyOf(measures);
    }

    public record Bar(List<Event> events) {
        public Bar {
            events = List.copyOf(events);
        }
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = NoteEvent.class, name = "NOTE"),
            @JsonSubTypes.Type(value = RestEvent.class, name = "REST")
    })
    public sealed interface Event permits NoteEvent, RestEvent {
        int steps();
    }

    public record NoteEvent(String pitchClass, int octave, int steps) implements Event {}
    public record RestEvent(int steps) implements Event {}
}
