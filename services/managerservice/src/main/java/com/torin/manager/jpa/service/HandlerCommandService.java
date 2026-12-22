package com.torin.manager.jpa.service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.torin.manager.command.StartHandlerCommand;
import com.torin.manager.command.StopHandlerCommand;
import com.torin.manager.common.exception.OperationStateException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.AggregateType;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerDesiredState;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.dto.OperationType;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.OutboxMessage;
import com.torin.manager.jpa.entity.Worker;
import com.torin.manager.jpa.port.HandlerPort;
import com.torin.manager.jpa.port.HandlerRoutingPort;
import com.torin.manager.jpa.port.OperationPort;
import com.torin.manager.jpa.port.OutboxPort;
import com.torin.manager.jpa.port.WorkerPort;

@Service
public class HandlerCommandService {

        private final HandlerPort handlerPort;

        private final HandlerRoutingPort handlerRoutingPort;

        private final OperationPort operationPort;

        private final WorkerPort workerPort;

        private final OutboxFactory outboxFactory;

        private final OutboxPort outboxPort;

        private final TimeBasedEpochGenerator UUIDv7 = Generators.timeBasedEpochGenerator();

        public HandlerCommandService(HandlerPort handlerPort,
                        OperationPort operationPort, WorkerPort workerPort,
                        OutboxFactory outboxFactory, HandlerRoutingPort handlerRoutingPort,
                        OutboxPort outboxPort) {
                this.handlerPort = handlerPort;
                this.operationPort = operationPort;
                this.workerPort = workerPort;
                this.outboxFactory = outboxFactory;
                this.handlerRoutingPort = handlerRoutingPort;
                this.outboxPort = outboxPort;
        }

        @Transactional
        public UUID start(Long handlerId) {
                Handler handler = handlerPort.findByIdForUpdate(handlerId)
                                .orElseThrow(() -> new ResourceNotFoundException("Handler not found: " + handlerId));

                if (handler.getActualState() == HandlerActualState.RUNNING &&
                                handler.getDesiredState() == HandlerDesiredState.RUNNING) {
                        throw new OperationStateException("Handler is already running");
                }

                Optional<Operation> operation = operationPort.findActiveByHandlerId(handlerId);

                if (operation.isPresent()) {
                        throw new OperationStateException("Handler has active operation: " + operation.get().getId());
                }

                return startLockedHandler(handler);
        }

        private UUID startLockedHandler(Handler handler) {
                Optional<Worker> worker = workerPort.acquireWorker();
                if (worker.isEmpty()) {
                        throw new OperationStateException("No available worker");
                }

                return createStart(handler, worker.get());
        }

        private UUID createStart(Handler handler, Worker worker) {

                UUID operationId = UUIDv7.generate();

                Operation operation = new Operation();

                operation.setId(operationId);

                operation.setHandlerId(handler.getId());

                operation.setType(OperationType.START_HANDLER);

                operation.setStatus(OperationStatus.RUNNING);

                operation.setWorkerId(worker.getWorkerId());

                operation.setDeadlineAt(Instant.now().plusSeconds(60));

                handler.setDesiredState(HandlerDesiredState.RUNNING);

                handler.setActualState(HandlerActualState.STARTING);

                HandlerRouting routing = new HandlerRouting();

                routing.setHandler(handler);

                routing.setWorker(worker);

                StartHandlerCommand command = new StartHandlerCommand(
                                UUIDv7.generate(),
                                operationId,
                                handler.getId(),
                                worker.getWorkerId());

                OutboxMessage outbox = outboxFactory.create(
                                EventType.START_HANDLER,
                                AggregateType.handler,
                                worker.getWorkerId(),
                                command);

                operationPort.persist(operation);
                handlerRoutingPort.persist(routing);
                outboxPort.persist(outbox);

                return operationId;
        }

        @Transactional
        public UUID stop(Long handlerId) {
                Handler handler = handlerPort.findByIdForUpdate(handlerId)
                                .orElseThrow(() -> new ResourceNotFoundException("Handler not found: " + handlerId));

                if (handler.getActualState() == HandlerActualState.STOPPED &&
                                handler.getDesiredState() == HandlerDesiredState.STOPPED) {

                        throw new OperationStateException("Handler already stopped");
                }

                Optional<Operation> operation = operationPort.findActiveByHandlerId(handlerId);

                if (operation.isPresent()) {
                        throw new OperationStateException("Handler has active operation: " + operation.get().getId());
                }
                return createStop(handler);
        }

        @Transactional
        public UUID cancelActiveOperation(Long handlerId) {
                Handler handler = handlerPort.findByIdForUpdate(handlerId)
                                .orElseThrow(() -> new ResourceNotFoundException("Handler not found: " + handlerId));

                Optional<Operation> operation = operationPort.findActiveByHandlerId(handlerId);

                if (operation.isEmpty()) {
                        throw new OperationStateException("Handler not has active operation");
                }

                return cancelOrStopExisting(handler, operation.get());
        }

        private UUID cancelOrStopExisting(Handler handler, Operation operation) {

                if (operation.getStatus() == OperationStatus.CANCELLING) {
                        return operation.getId();
                }

                operation.setStatus(OperationStatus.CANCELLING);

                operation.setDeadlineAt(Instant.now().plusSeconds(30));

                operation.setUpdatedAt(Instant.now());

                if (operation.getType() == OperationType.START_HANDLER) {
                        handler.setDesiredState(HandlerDesiredState.STOPPED);

                        handler.setActualState(HandlerActualState.STOPPING);

                        StopHandlerCommand command = new StopHandlerCommand(
                                        UUIDv7.generate(),
                                        operation.getId(),
                                        handler.getId(),
                                        operation.getWorkerId());

                        OutboxMessage outbox = outboxFactory.create(
                                        EventType.STOP_HANDLER,
                                        AggregateType.handler,
                                        operation.getWorkerId(),
                                        command);

                        outboxPort.persist(outbox);

                        return operation.getId();

                } else if (operation.getType() == OperationType.STOP_HANDLER) {
                        handler.setDesiredState(HandlerDesiredState.RUNNING);

                        handler.setActualState(HandlerActualState.STARTING);

                        StartHandlerCommand command = new StartHandlerCommand(
                                        UUIDv7.generate(),
                                        operation.getId(),
                                        handler.getId(),
                                        operation.getWorkerId());

                        OutboxMessage outbox = outboxFactory.create(
                                        EventType.START_HANDLER,
                                        AggregateType.handler,
                                        operation.getWorkerId(),
                                        command);

                        outboxPort.persist(outbox);

                        return operation.getId();
                } else {
                        throw new OperationStateException(
                                        "Cannot stop handler "
                                                        + handler.getId()
                                                        + " because operation "
                                                        + operation.getId()
                                                        + " has type "
                                                        + operation.getType());
                }
        }

        private UUID createStop(Handler handler) {

                HandlerRouting handlerRouting = handlerRoutingPort.findByHandlerId(handler.getId())
                                .orElseThrow(() -> new ResourceNotFoundException("Handler has no routing"));

                UUID operationId = UUIDv7.generate();

                Operation operation = new Operation();

                operation.setId(operationId);

                operation.setHandlerId(handler.getId());

                operation.setType(OperationType.STOP_HANDLER);

                operation.setStatus(OperationStatus.RUNNING);

                operation.setWorkerId(handlerRouting.getWorker().getWorkerId());

                operation.setDeadlineAt(Instant.now().plusSeconds(30));

                handler.setDesiredState(HandlerDesiredState.STOPPED);

                handler.setActualState(HandlerActualState.STOPPING);

                StopHandlerCommand command = new StopHandlerCommand(
                                UUIDv7.generate(),
                                operationId,
                                handler.getId(),
                                handlerRouting.getWorker().getWorkerId());

                OutboxMessage outbox = outboxFactory.create(
                                EventType.STOP_HANDLER,
                                AggregateType.handler,
                                handlerRouting.getWorker().getWorkerId(),
                                command);

                operationPort.persist(operation);
                outboxPort.persist(outbox);

                return operationId;
        }
}
