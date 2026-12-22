package com.torin.manager.jpa.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.torin.manager.command.ResponseSessionCommand;
import com.torin.manager.command.StartSessionCommand;
import com.torin.manager.command.StopSessionCommand;
import com.torin.manager.common.exception.OperationStateException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.AggregateType;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.dto.OperationType;
import com.torin.manager.dto.ResponseSessionDTO;
import com.torin.manager.dto.SessionModalDTO;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.OutboxMessage;
import com.torin.manager.jpa.entity.Worker;
import com.torin.manager.jpa.port.OperationPort;
import com.torin.manager.jpa.port.OutboxPort;
import com.torin.manager.jpa.port.WorkerPort;

import tools.jackson.databind.json.JsonMapper;

@Service
public class SessionCommandService {

        private final OperationPort operationPort;

        private final WorkerPort workerPort;

        private final OutboxPort outboxPort;

        private final OutboxFactory outboxFactory;

        private final JsonMapper jsonMapper;

        private final TimeBasedEpochGenerator UUIDv7 = Generators.timeBasedEpochGenerator();

        public SessionCommandService(OperationPort operationPort, WorkerPort workerPort,
                        OutboxFactory outboxFactory, JsonMapper jsonMapper, OutboxPort outboxPort) {
                this.operationPort = operationPort;
                this.workerPort = workerPort;
                this.outboxFactory = outboxFactory;
                this.jsonMapper = jsonMapper;
                this.outboxPort = outboxPort;
        }

        @Transactional
        public UUID start(SessionModalDTO session) {
                operationPort.findActiveSession()
                                .ifPresent(operation -> {
                                        throw new OperationStateException(
                                                        "An active operation is in progress, operationId: "
                                                                        + operation.getId());
                                });
                Worker worker = workerPort.acquireWorker()
                                .orElseThrow(() -> new OperationStateException("No available worker"));
                return createStart(worker, session);
        }

        private UUID createStart(Worker worker, SessionModalDTO session) {

                UUID operationId = UUIDv7.generate();

                Operation operation = new Operation();

                operation.setId(operationId);

                operation.setType(OperationType.CREATE_SESSION);

                operation.setStatus(OperationStatus.RUNNING);

                operation.setWorkerId(worker.getWorkerId());

                operation.setInputConfig(jsonMapper.valueToTree(session));

                operation.setDeadlineAt(Instant.now().plusSeconds(60));

                StartSessionCommand command = new StartSessionCommand(
                                UUID.randomUUID(),
                                operationId,
                                worker.getWorkerId(),
                                session.apiId(),
                                session.hash(),
                                session.phone(),
                                session.withQR());

                OutboxMessage outbox = outboxFactory.create(
                                EventType.START_SESSION,
                                AggregateType.session,
                                worker.getWorkerId(),
                                command);
                operationPort.persist(operation);
                outboxPort.persist(outbox);
                return operationId;
        }

        @Transactional
        public UUID stop() {
                Operation operation = operationPort.findActiveSession()
                                .orElseThrow(() -> new ResourceNotFoundException("Active session not found"));
                return cancelOrStopExisting(operation);
        }

        private UUID cancelOrStopExisting(Operation operation) {

                if (operation.getStatus() == OperationStatus.CANCELLING) {
                        return operation.getId();
                }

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
                outboxPort.persist(outbox);
                return operation.getId();
        }

        @Transactional
        public void sessionResponse(ResponseSessionDTO data) {
                Operation operation = operationPort.findActiveSession()
                                .orElseThrow(() -> new IllegalStateException("Active operation not exists"));
                provideValue(operation, data);
        }

        private void provideValue(Operation operation, ResponseSessionDTO data) {

                operation.setUpdatedAt(Instant.now());

                operation.setDeadlineAt(Instant.now().plusSeconds(30));

                ResponseSessionCommand command = new ResponseSessionCommand(
                                UUID.randomUUID(),
                                operation.getId(),
                                operation.getWorkerId(),
                                data.type(),
                                data.value());

                OutboxMessage outbox = outboxFactory.create(
                                EventType.RESPONSE_SESSION,
                                AggregateType.session,
                                operation.getWorkerId(),
                                command);

                outboxPort.persist(outbox);
        }
}
