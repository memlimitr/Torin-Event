package com.torin.manager.jpa.service;

import org.springframework.stereotype.Component;

import com.torin.manager.dto.EventType;
import com.torin.manager.event.UiEvent;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component 
public class UIEventFactory {
    private final JsonMapper jsonMapper;

    public UIEventFactory(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public UiEvent create(EventType type, Object payload) {
        JsonNode data = jsonMapper.valueToTree(payload);
        return new UiEvent(type, data);
    }
}
