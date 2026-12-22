package com.torin.manager.jpa.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.InvalidRequestException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.AggregateType;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.event.SessionEvent;
import com.torin.manager.event.data.SessionData;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.OutboxMessage;
import com.torin.manager.jpa.port.OperationPort;
import com.torin.manager.jpa.port.OutboxPort;

@Service
public class SessionEventService {
        private final OperationPort operationPort;
        private final OutboxPort outboxPort;
        private final OutboxFactory outboxFactory;

        public SessionEventService(OperationPort operationPort, OutboxFactory outboxFactory, OutboxPort outboxPort) {
                this.operationPort = operationPort;
                this.outboxFactory = outboxFactory;
                this.outboxPort = outboxPort;
        }

        @Transactional
        public void handleSessionSuccess(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not exists with id: " + event.operationId()));
                operation.setStatus(OperationStatus.COMPLETED);
                operation.setMessage(event.message());
                OutboxMessage outboxMessage = outboxFactory.create(EventType.SESSION_SUCCESS,
                                AggregateType.ui_event,
                                operation.getWorkerId(),
                                new SessionData(event.operationId(),
                                                null,
                                                event.message()));
                outboxPort.persist(outboxMessage);
        }

        @Transactional
        public void handleSessionFailed(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not exists with id: " + event.operationId()));
                operation.setStatus(OperationStatus.FAILED);
                operation.setError(event.message());
                OutboxMessage outboxMessage = outboxFactory.create(EventType.SESSION_FAILED,
                                AggregateType.ui_event,
                                operation.getWorkerId(),
                                new SessionData(event.operationId(),
                                                null,
                                                event.message()));
                outboxPort.persist(outboxMessage);
        }

        @Transactional
        public void handleSessionCanceled(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not exists with id: " + event.operationId()));
                operation.setStatus(OperationStatus.CANCELLED);
                OutboxMessage outboxMessage = outboxFactory.create(EventType.SESSION_CANCELED,
                                AggregateType.ui_event,
                                operation.getWorkerId(),
                                new SessionData(event.operationId(),
                                                null,
                                                event.message()));
                outboxPort.persist(outboxMessage);
        }

        @Transactional
        public void handleSessionRequest(SessionEvent event) {
                Operation operation = operationPort.findByIdForUpdate(event.operationId()).orElseThrow(
                                () -> new ResourceNotFoundException("Operation not exists with id: " + event.operationId()));
                operation.setStage(event.stage().toString());
                OutboxMessage outboxMessage = outboxFactory.create(EventType.SESSION_REQUEST,
                                AggregateType.ui_event,
                                operation.getWorkerId(), new SessionData(
                                                event.operationId(),
                                                event.stage().toString(),
                                                null));
                outboxPort.persist(outboxMessage);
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
                OutboxMessage outboxMessage = outboxFactory.create(EventType.SESSION_QR_CODE,
                                AggregateType.ui_event,
                                operation.getWorkerId(), new SessionData(
                                                event.operationId(),
                                                event.stage().toString(),
                                                event.message()));
                outboxPort.persist(outboxMessage);
        }
}
