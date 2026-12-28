package com.torin.manager.event;

import com.torin.manager.dto.EventType;

import tools.jackson.databind.JsonNode;

public record UiEvent(
        EventType type,
        JsonNode data
) {
        
}
