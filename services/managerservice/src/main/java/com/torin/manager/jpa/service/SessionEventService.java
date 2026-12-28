package com.torin.manager.jpa.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.InvalidRequestException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.event.SessionEvent;
import com.torin.manager.event.UiEvent;
import com.torin.manager.event.data.SessionData;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.port.OperationPort;

@Service
public class SessionEventService {
        private final OperationPort operationPort;
        private final UIEventFactory uiEventFactory;
        private final ApplicationEventPublisher publisher;

        public SessionEventService(OperationPort operationPort,
                        UIEventFactory uiEventFactory, ApplicationEventPublisher publisher) {
                this.operationPort = operationPort;
                this.uiEventFactory = uiEventFactory;
                this.publisher = publisher;
        }

        @Transactional
        public void handleSessionSuccess(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException(
                                                "Operation not exists with id: " + event.operationId()));
                operation.setStatus(OperationStatus.COMPLETED);
                operation.setMessage(event.message());
                UiEvent uiEvent = uiEventFactory.create(EventType.SESSION_SUCCESS,
                                new SessionData(event.operationId(),
                                                null,
                                                event.message()));
                publisher.publishEvent(uiEvent);
        }

        @Transactional
        public void handleSessionFailed(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException(
                                                "Operation not exists with id: " + event.operationId()));
                operation.setStatus(OperationStatus.FAILED);
                operation.setError(event.message());
                UiEvent uiEvent = uiEventFactory.create(EventType.SESSION_FAILED,
                                new SessionData(event.operationId(),
                                                null,
                                                event.message()));
                publisher.publishEvent(uiEvent);
        }

        @Transactional
        public void handleSessionCanceled(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException(
                                                "Operation not exists with id: " + event.operationId()));
                operation.setStatus(OperationStatus.CANCELLED);
                UiEvent uiEvent = uiEventFactory.create(EventType.SESSION_CANCELED,
                                new SessionData(event.operationId(),
                                                null,
                                                event.message()));
                publisher.publishEvent(uiEvent);
        }

        @Transactional
        public void handleSessionRequest(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException(
                                                "Operation not exists with id: " + event.operationId()));
                operation.setStage(event.stage().toString());
                UiEvent uiEvent = uiEventFactory.create(EventType.SESSION_REQUEST, new SessionData(
                                event.operationId(),
                                event.stage().toString(),
                                null));
                publisher.publishEvent(uiEvent);
        }

        @Transactional
        public void handleSessionQRCode(SessionEvent event) {
                if (event.stage() == null) {
                        throw new InvalidRequestException("Stage in event is must not null");
                }
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException(
                                                "Operation not exists with id: " + event.operationId()));
                operation.setStage(event.stage().toString());
                operation.setMessage(event.message());
                UiEvent uiEvent = uiEventFactory.create(EventType.SESSION_QR_CODE,
                                new SessionData(
                                                event.operationId(),
                                                event.stage().toString(),
                                                event.message()));
                publisher.publishEvent(uiEvent);
        }
}
