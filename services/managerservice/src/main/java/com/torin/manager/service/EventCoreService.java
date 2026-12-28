package com.torin.manager.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.torin.manager.event.UiEvent;
import com.torin.manager.jpa.common.UiEventPublisher;

@Component 
public class EventCoreService {
    private final UiEventPublisher uiEventPublisher;

    public EventCoreService(UiEventPublisher uiEventPublisher) {
        this.uiEventPublisher = uiEventPublisher;
    }

    @TransactionalEventListener (phase = TransactionPhase.AFTER_COMMIT)
    public void handle(UiEvent event) {
        uiEventPublisher.publish(event);
    }
}
