package com.torin.manager.jpa.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.NotificationsDto;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.event.HandlerFailedEvent;
import com.torin.manager.event.HandlerStartedEvent;
import com.torin.manager.event.HandlerStoppedEvent;
import com.torin.manager.event.UiEvent;
import com.torin.manager.event.data.HandlerData;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.port.HandlerRoutingPort;
import com.torin.manager.jpa.port.OperationPort;

@Service
public class HandlerEventService {

        private final HandlerRoutingPort handlerRoutingPort;
        private final OperationPort operationPort;
        private final UIEventFactory uiEventFactory;
        private final ApplicationEventPublisher publisher;
        private final NotificationsService notificationsService;

        public HandlerEventService(HandlerRoutingPort handlerRoutingPort,
                        OperationPort operationPort,
                        NotificationsService notificationService, ApplicationEventPublisher publisher,
                        UIEventFactory uiEventFactory) {
                this.handlerRoutingPort = handlerRoutingPort;
                this.operationPort = operationPort;
                this.notificationsService = notificationService;
                this.publisher = publisher;
                this.uiEventFactory = uiEventFactory;
        }

        @Transactional
        public void handleStarted(HandlerStartedEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not found: " + event.operationId()));
                HandlerRouting handlerRouting = handlerRoutingPort.findByHandlerId(event.handlerId()).orElseThrow(
                                () -> new ResourceNotFoundException("HandlerRouting not found: " + event.handlerId()));
                if (!handlerRouting.getWorker().getWorkerId().equals(event.workerId())) {
                        return;
                }
                OperationStatus status = operation.getStatus() == OperationStatus.RUNNING
                                ? OperationStatus.COMPLETED
                                : OperationStatus.CANCELLED;
                operation.setStatus(status);
                Handler handler = handlerRouting.getHandler();
                handler.setActualState(HandlerActualState.RUNNING);

                UiEvent uiEvent = uiEventFactory.create(EventType.HANDLER_STARTED,
                                new HandlerData(event.handlerId(), event.operationId(), event.workerId(), null));

                publisher.publishEvent(uiEvent);
        }

        @Transactional
        public void handleStopped(HandlerStoppedEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not found: " + event.operationId()));
                HandlerRouting handlerRouting = handlerRoutingPort.findByHandlerId(event.handlerId()).orElseThrow(
                                () -> new ResourceNotFoundException("HandlerRouting not found: " + event.handlerId()));
                if (!handlerRouting.getWorker().getWorkerId().equals(event.workerId())) {
                        return;
                }
                OperationStatus status = operation.getStatus() == OperationStatus.RUNNING
                                ? OperationStatus.COMPLETED
                                : OperationStatus.CANCELLED;
                operation.setStatus(status);
                Handler handler = handlerRouting.getHandler();
                handler.setActualState(HandlerActualState.STOPPED);
                handlerRoutingPort.deleteById(handlerRouting.getHandlerId());
                handler.setHandlerRouting(null);

                UiEvent uiEvent = uiEventFactory.create(EventType.HANDLER_STOPPED,
                                new HandlerData(event.handlerId(), event.operationId(), event.workerId(), null));
                publisher.publishEvent(uiEvent);
        }

        @Transactional
        public void handleFailed(HandlerFailedEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not found: " + event.operationId()));
                HandlerRouting handlerRouting = handlerRoutingPort.findByHandlerId(event.handlerId()).orElseThrow(
                                () -> new ResourceNotFoundException("HandlerRouting not found: " + event.handlerId()));
                if (!handlerRouting.getWorker().getWorkerId().equals(event.workerId())) {
                        return;
                }
                operation.setStatus(OperationStatus.FAILED);

                operation.setError(event.error());
                Handler handler = handlerRouting.getHandler();
                handler.setActualState(HandlerActualState.FAILED);
                handlerRoutingPort.deleteById(event.handlerId());
                handler.setHandlerRouting(null);
                NotificationsDto notif = notificationsService.addNotifications(EventType.HANDLER_FAILED,
                                event.handlerId().toString());
                UiEvent uiEventHandler = uiEventFactory.create(EventType.HANDLER_FAILED,
                                new HandlerData(event.handlerId(), event.operationId(),
                                                event.workerId(), event.error()));
                UiEvent uiEventNotif = uiEventFactory.create(
                                EventType.NOTIFICATION, notif);
                publisher.publishEvent(uiEventNotif);
                publisher.publishEvent(uiEventHandler);
        }
}
