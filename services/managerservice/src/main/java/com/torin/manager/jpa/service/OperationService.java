package com.torin.manager.jpa.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.command.StartHandlerCommand;
import com.torin.manager.command.StopHandlerCommand;
import com.torin.manager.command.StopSessionCommand;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.AggregateType;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerDesiredState;
import com.torin.manager.dto.OperationSessionDTO;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.dto.OperationType;
import com.torin.manager.event.data.HandlerData;
import com.torin.manager.event.data.SessionData;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.OutboxMessage;
import com.torin.manager.jpa.port.HandlerPort;
import com.torin.manager.jpa.port.OperationPort;
import com.torin.manager.jpa.port.OutboxPort;

import tools.jackson.databind.json.JsonMapper;

@Service
public class OperationService {

        private final OperationPort operationPort;
        private final HandlerPort handlerPort;
        private final OutboxPort outboxPort;
        private final OutboxFactory outboxFactory;
        private final JsonMapper jsonMapper;

        public OperationService(OperationPort operationPort, HandlerPort handlerPort,
                        OutboxFactory outboxFactory, OutboxPort outboxPort,
                        JsonMapper jsonMapper) {
                this.operationPort = operationPort;
                this.handlerPort = handlerPort;
                this.outboxFactory = outboxFactory;
                this.outboxPort = outboxPort;
                this.jsonMapper = jsonMapper;
        }

        @Transactional
        public void timeout() {
                List<Operation> operations = operationPort.findExpiredOperationIdsByStatus(
                                List.of(OperationStatus.CANCELLING, OperationStatus.RUNNING));
                for (Operation operation : operations) {
                        if (operation.getDeadlineAt() == null) {
                                continue;
                        }

                        if (operation.getDeadlineAt().isAfter(Instant.now())) {
                                continue;
                        }

                        switch (operation.getStatus()) {
                                case RUNNING -> timeoutRunning(operation);

                                case CANCELLING -> timeoutCancelling(operation);

                                case COMPLETED, CANCELLED, FAILED, TIMED_OUT -> {
                                }
                        }
                }
        }

        @Transactional(readOnly = true)
        public OperationSessionDTO findActiveSessionStage() {
                return operationPort.findActiveSession().map(this::toOperationSessionDTO)
                                .orElseThrow(() -> new ResourceNotFoundException("Active session not found"));
        }

        private void timeoutCancelling(Operation operation) {

                operation.setStatus(OperationStatus.TIMED_OUT);

                operation.setError("Stop operation time_out");

                if (operation.getHandlerId() == null) {
                        return;
                }

                Optional<Handler> handlerOp = handlerPort.findByIdForUpdate(operation.getHandlerId());

                if (handlerOp.isPresent()) {
                        Handler handler = handlerOp.get();
                        handler.setActualState(HandlerActualState.LOST);
                        OutboxMessage outboxMessage = outboxFactory.create(EventType.HANDLER_LOST,
                                        AggregateType.ui_event, operation.getWorkerId(),
                                        new HandlerData(handler.getId(),
                                                        operation.getId(),
                                                        operation.getWorkerId(),
                                                        null));
                        outboxPort.persist(outboxMessage);
                }
        }

        private void timeoutRunning(Operation operation) {
                if (operation.getType() == OperationType.CREATE_SESSION) {
                        requestStopAfterTimeoutSession(operation);
                } else {
                        Optional<Handler> handlerOp = handlerPort.findByIdForUpdate(operation.getHandlerId());
                        if (handlerOp.isPresent()) {
                                Handler handler = handlerOp.get();
                                HandlerRouting handlerRouting = handler.getHandlerRouting();
                                if (handlerRouting != null) {
                                        handleTimeoutWithRouting(operation, handler, handlerRouting);
                                } else {
                                        handleTimeoutWithoutRouting(operation, handler);
                                }
                        }
                }

        }

        private void handleTimeoutWithoutRouting(Operation operation, Handler handler) {
                handler.setActualState(HandlerActualState.LOST);

                operation.setStatus(OperationStatus.TIMED_OUT);

                operation.setError("Operation timeout: handler routing not found");

                OutboxMessage outboxMessage = outboxFactory.create(EventType.HANDLER_LOST,
                                AggregateType.ui_event, operation.getWorkerId(),
                                new HandlerData(handler.getId(), operation.getId(), operation.getWorkerId(), null));
                outboxPort.persist(outboxMessage);
        }

        private void handleTimeoutWithRouting(Operation operation, Handler handler, HandlerRouting routing) {

                operation.setStatus(OperationStatus.CANCELLING);

                operation.setError("Operation timeout");

                operation.setDeadlineAt(Instant.now().plusSeconds(30));

                if (operation.getType() == OperationType.START_HANDLER) {
                        handler.setDesiredState(HandlerDesiredState.STOPPED);

                        handler.setActualState(HandlerActualState.STOPPING);

                        StopHandlerCommand command = new StopHandlerCommand(
                                        UUID.randomUUID(),
                                        operation.getId(),
                                        handler.getId(),
                                        routing.getWorker().getWorkerId());

                        OutboxMessage outbox = outboxFactory.create(
                                        EventType.STOP_HANDLER,
                                        AggregateType.handler,
                                        routing.getWorker().getWorkerId(),
                                        command);

                        OutboxMessage uiEvent = outboxFactory.create(EventType.HANDLER_STOPPING, AggregateType.ui_event,
                                        routing.getWorker().getWorkerId(),
                                        new HandlerData(handler.getId(), operation.getId(),
                                                        routing.getWorker().getWorkerId(),
                                                        null));

                        outboxPort.persist(outbox);
                        outboxPort.persist(uiEvent);
                } else if (operation.getType() == OperationType.STOP_HANDLER) {
                        handler.setDesiredState(HandlerDesiredState.RUNNING);

                        handler.setActualState(HandlerActualState.STARTING);

                        StartHandlerCommand command = new StartHandlerCommand(
                                        UUID.randomUUID(),
                                        operation.getId(),
                                        handler.getId(),
                                        routing.getWorker().getWorkerId());

                        OutboxMessage outbox = outboxFactory.create(
                                        EventType.START_HANDLER,
                                        AggregateType.handler,
                                        routing.getWorker().getWorkerId(),
                                        command);

                        OutboxMessage uiEvent = outboxFactory.create(EventType.HANDLER_STARTING, AggregateType.ui_event,
                                        routing.getWorker().getWorkerId(),
                                        new HandlerData(handler.getId(), operation.getId(),
                                                        routing.getWorker().getWorkerId(),
                                                        null));

                        outboxPort.persist(outbox);
                        outboxPort.persist(uiEvent);
                }
        }

        private void requestStopAfterTimeoutSession(Operation operation) {

                operation.setStatus(OperationStatus.CANCELLING);

                operation.setUpdatedAt(Instant.now());

                operation.setDeadlineAt(Instant.now().plusSeconds(30));

                StopSessionCommand command = new StopSessionCommand(
                                UUID.randomUUID(),
                                operation.getId(),
                                operation.getWorkerId());

                OutboxMessage outbox = outboxFactory.create(
                                EventType.STOP_SESSION,
                                AggregateType.session,
                                operation.getWorkerId(),
                                command);

                OutboxMessage uiEvent = outboxFactory.create(EventType.SESSION_CANCELLING, AggregateType.ui_event,
                                operation.getWorkerId(),
                                new SessionData(operation.getId(), operation.getStage(), null));

                outboxPort.persist(outbox);
                outboxPort.persist(uiEvent);
        }

        private OperationSessionDTO toOperationSessionDTO(Operation operation) {
                return new OperationSessionDTO(
                                operation.getId(),
                                jsonMapper.valueToTree(operation.getInputConfig()),
                                operation.getStage(),
                                operation.getMessage());
        }

}
