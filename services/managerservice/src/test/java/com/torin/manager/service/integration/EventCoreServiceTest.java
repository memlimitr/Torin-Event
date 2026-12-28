package com.torin.manager.service.integration;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

import com.torin.manager.dto.EventType;
import com.torin.manager.event.UiEvent;
import com.torin.manager.jpa.common.UiEventPublisher;
import com.torin.manager.jpa.service.UIEventFactory;


class EventCoreServiceTest extends AbstractPostgresIT {

    @MockitoBean
    UiEventPublisher publisher;

    @Autowired
    ApplicationEventPublisher applicationEventPublisher;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    UIEventFactory uiEventFactory;

    @Test
    void shouldPublishAfterCommit() {
        UiEvent event = uiEventFactory.create(
                EventType.HANDLER_STOPPING,
                Map.of()
        );

        transactionTemplate.executeWithoutResult(status -> {
            applicationEventPublisher.publishEvent(event);

            verifyNoInteractions(publisher);
        });

        verify(publisher).publish(event);
    }

    @Test
    void shouldNotPublishAfterRollback() {
        UiEvent event = uiEventFactory.create(
                EventType.HANDLER_STOPPING,
                Map.of()
        );

        transactionTemplate.executeWithoutResult(status -> {
            applicationEventPublisher.publishEvent(event);
            status.setRollbackOnly();
        });

        verifyNoInteractions(publisher);
    }
}
