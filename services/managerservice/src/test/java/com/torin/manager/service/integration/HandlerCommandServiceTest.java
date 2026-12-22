package com.torin.manager.service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.torin.manager.common.exception.OperationStateException;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerDesiredState;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.dto.OperationType;
import com.torin.manager.dto.WorkerStatus;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.Session;
import com.torin.manager.jpa.entity.Worker;
import com.torin.manager.jpa.repository.HandlerRepository;
import com.torin.manager.jpa.repository.HandlerRoutingRepository;
import com.torin.manager.jpa.repository.OperationRepository;
import com.torin.manager.jpa.repository.OutboxRepository;
import com.torin.manager.jpa.repository.SessionsRepository;
import com.torin.manager.jpa.repository.WorkerRepository;
import com.torin.manager.jpa.service.HandlerCommandService;

import jakarta.persistence.EntityManager;

public class HandlerCommandServiceTest extends AbstractPostgresIT {
    @Autowired
    HandlerCommandService handlerCommandService;

    @Autowired
    WorkerRepository workerRepository;

    @Autowired
    SessionsRepository sessionsRepository;

    @Autowired
    HandlerRepository handlerRepository;

    @Autowired
    HandlerRoutingRepository handlerRoutingRepository;

    @Autowired
    OperationRepository operationRepository;

    @Autowired
    OutboxRepository outboxRepository;

    @Autowired
    EntityManager entityManager;

    TimeBasedEpochGenerator UUIDv7 = Generators.timeBasedEpochGenerator();

    @Test
    @Transactional
    void shouldStartHandler() {
        String phone = "79999999999";
        Worker worker = new Worker();
        worker.setWorkerId("worker-1");
        worker.setStatus(WorkerStatus.ONLINE);
        worker.setCapacity(5);
        worker.setHostname("internal");
        workerRepository.save(worker);

        Session session = new Session();
        session.setPhone(phone);
        sessionsRepository.save(session);

        Handler handler = new Handler();
        handler.setApiId(123L);
        handler.setHash("hash");
        handler.setPhone(phone);
        handler.setActualState(HandlerActualState.STOPPED);
        handler.setDesiredState(HandlerDesiredState.STOPPED);
        handlerRepository.save(handler);

        entityManager.flush();
        entityManager.clear();

        UUID operationId = handlerCommandService.start(handler.getId());

        assertThat(handlerRepository.findById(handler.getId())).isPresent()
                .get().extracting(Handler::getActualState).isEqualTo(HandlerActualState.STARTING);

        Operation operation = operationRepository.findById(operationId).orElseThrow();
        assertThat(operation.getStatus()).isEqualTo(OperationStatus.RUNNING);
        assertThat(operation.getType()).isEqualTo(OperationType.START_HANDLER);

        HandlerRouting handlerRouting = handlerRoutingRepository.findById(handler.getId()).orElseThrow();

        assertThat(handlerRouting.getWorker().getWorkerId()).isEqualTo(worker.getWorkerId());

        assertThat(outboxRepository.findAll()).hasSize(1);
    }

    @ParameterizedTest
    @MethodSource("cases")
    @Transactional
    void shouldStopHandler(boolean addActiveOperation, OperationType type) {
        String phone = "79999999999";
        Worker worker = new Worker();
        worker.setWorkerId("worker-1");
        worker.setStatus(WorkerStatus.ONLINE);
        worker.setCapacity(5);
        worker.setHostname("internal");
        workerRepository.save(worker);

        Session session = new Session();
        session.setPhone(phone);
        sessionsRepository.save(session);

        Handler handler = new Handler();
        handler.setApiId(123L);
        handler.setHash("hash");
        handler.setPhone(phone);
        handler.setActualState(HandlerActualState.RUNNING);
        handler.setDesiredState(HandlerDesiredState.RUNNING);
        handlerRepository.save(handler);

        HandlerRouting routing = new HandlerRouting();
        routing.setHandler(handler);
        routing.setWorker(worker);
        handlerRoutingRepository.save(routing);

        if (addActiveOperation) {
            Operation operation = new Operation();
            operation.setId(UUIDv7.generate());
            operation.setType(type);
            operation.setStatus(OperationStatus.RUNNING);
            operation.setHandlerId(handler.getId());
            operation.setWorkerId(worker.getWorkerId());
            operation.setDeadlineAt(Instant.EPOCH);
            operationRepository.save(operation);
        }
        entityManager.flush();
        entityManager.clear();

        if (addActiveOperation) {
            OperationStateException ex = assertThrows(OperationStateException.class,
                    () -> handlerCommandService.stop(handler.getId()));
            assertThat(ex.getMessage()).contains("Handler has active operation");
        } else {
            UUID operationId = handlerCommandService.stop(handler.getId());
            assertThat(handlerRepository.findById(handler.getId())).isPresent()
                    .get().extracting(Handler::getActualState).isEqualTo(HandlerActualState.STOPPING);

            Operation operation = operationRepository.findById(operationId).orElseThrow();
            assertThat(operation.getStatus()).isEqualTo(OperationStatus.RUNNING);
            assertThat(operation.getType()).isEqualTo(OperationType.STOP_HANDLER);

            assertThat(outboxRepository.findAll()).hasSize(1);
        }

    }

    @Test
    @Transactional
    void shouldStartHandlerErrorHandlerIsRunning() {
        String phone = "79999999999";
        Worker worker = new Worker();
        worker.setWorkerId("worker-1");
        worker.setStatus(WorkerStatus.ONLINE);
        worker.setCapacity(5);
        worker.setHostname("internal");
        workerRepository.save(worker);

        Session session = new Session();
        session.setPhone(phone);
        sessionsRepository.save(session);

        Handler handler = new Handler();
        handler.setApiId(123L);
        handler.setHash("hash");
        handler.setPhone(phone);
        handler.setActualState(HandlerActualState.RUNNING);
        handler.setDesiredState(HandlerDesiredState.RUNNING);
        handlerRepository.save(handler);

        OperationStateException exception = assertThrows(OperationStateException.class,
                () -> handlerCommandService.start(handler.getId()));

        assertThat(exception.getMessage()).isEqualTo("Handler is already running");
    }

    @Test
    @Transactional
    void shouldStartHandlerErrorHasActiveOperation() {
        String phone = "79999999999";
        Worker worker = new Worker();
        worker.setWorkerId("worker-1");
        worker.setStatus(WorkerStatus.ONLINE);
        worker.setCapacity(5);
        worker.setHostname("internal");
        workerRepository.save(worker);

        Session session = new Session();
        session.setPhone(phone);
        sessionsRepository.save(session);

        Handler handler = new Handler();
        handler.setApiId(123L);
        handler.setHash("hash");
        handler.setPhone(phone);
        handler.setActualState(HandlerActualState.STOPPED);
        handler.setDesiredState(HandlerDesiredState.STOPPED);
        handlerRepository.save(handler);

        Operation operation = new Operation();
        operation.setId(UUIDv7.generate());
        operation.setType(OperationType.START_HANDLER);
        operation.setStatus(OperationStatus.RUNNING);
        operation.setHandlerId(handler.getId());
        operation.setWorkerId(worker.getWorkerId());
        operation.setDeadlineAt(Instant.EPOCH);
        operationRepository.save(operation);

        OperationStateException exception = assertThrows(OperationStateException.class,
                () -> handlerCommandService.start(handler.getId()));

        assertThat(exception.getMessage()).isEqualTo("Handler has active operation: " + operation.getId());
    }

    @Test
    @Transactional
    void shouldStartHandlerErrorNoAvailableWorker() {
        String phone = "79999999999";

        Session session = new Session();
        session.setPhone(phone);
        sessionsRepository.save(session);

        Handler handler = new Handler();
        handler.setApiId(123L);
        handler.setHash("hash");
        handler.setPhone(phone);
        handler.setActualState(HandlerActualState.STOPPED);
        handler.setDesiredState(HandlerDesiredState.STOPPED);
        handlerRepository.save(handler);

        OperationStateException exception = assertThrows(OperationStateException.class,
                () -> handlerCommandService.start(handler.getId()));

        assertThat(exception.getMessage()).isEqualTo("No available worker");
    }

    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of(true, OperationType.START_HANDLER),
                Arguments.of(false, null));
    }
}
