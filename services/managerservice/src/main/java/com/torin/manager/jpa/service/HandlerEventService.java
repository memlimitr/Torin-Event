package com.torin.manager.jpa.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.AggregateType;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.NotificationsDto;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.event.HandlerFailedEvent;
import com.torin.manager.event.HandlerStartedEvent;
import com.torin.manager.event.HandlerStoppedEvent;
import com.torin.manager.event.data.HandlerData;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.OutboxMessage;
import com.torin.manager.jpa.port.HandlerRoutingPort;
import com.torin.manager.jpa.port.OperationPort;
import com.torin.manager.jpa.port.OutboxPort;

@Service
public class HandlerEventService {

        private final HandlerRoutingPort handlerRoutingPort;
        private final OperationPort operationPort;
        private final OutboxPort outboxPort;
        private final OutboxFactory outboxFactory;
        private final NotificationsService notificationsService;

        public HandlerEventService(HandlerRoutingPort handlerRoutingPort,
                        OperationPort operationPort, OutboxFactory outboxFactory, OutboxPort outboxPort,
                        NotificationsService notificationService) {
                this.handlerRoutingPort = handlerRoutingPort;
                this.operationPort = operationPort;
                this.outboxFactory = outboxFactory;
                this.outboxPort = outboxPort;
                this.notificationsService = notificationService;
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
                OutboxMessage outboxMessage = outboxFactory.create(EventType.HANDLER_STARTED, AggregateType.ui_event,
                                event.workerId(),
                                new HandlerData(event.handlerId(), event.operationId(), event.workerId(), null));

                outboxPort.persist(outboxMessage);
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

                OutboxMessage outboxMessage = outboxFactory.create(EventType.HANDLER_STOPPED, AggregateType.ui_event,
                                event.workerId(),
                                new HandlerData(event.handlerId(), event.operationId(), event.workerId(), null));
                outboxPort.persist(outboxMessage);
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
                OutboxMessage outboxMessage = outboxFactory.create(EventType.HANDLER_FAILED, AggregateType.ui_event,
                                event.workerId(), new HandlerData(event.handlerId(), event.operationId(),
                                                event.workerId(), event.error()));
                OutboxMessage outboxMessageNotif = outboxFactory.create(
                                EventType.NOTIFICATION,
                                AggregateType.ui_event,
                                event.workerId(), notif);
                outboxPort.persist(outboxMessage);
                outboxPort.persist(outboxMessageNotif);
        }
}
