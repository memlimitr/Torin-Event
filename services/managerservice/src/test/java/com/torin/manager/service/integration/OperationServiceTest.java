package com.torin.manager.service.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerDesiredState;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.dto.OperationType;
import com.torin.manager.dto.WorkerStatus;
import com.torin.manager.event.UiEvent;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.OutboxMessage;
import com.torin.manager.jpa.entity.Session;
import com.torin.manager.jpa.entity.Worker;
import com.torin.manager.jpa.repository.HandlerRepository;
import com.torin.manager.jpa.repository.HandlerRoutingRepository;
import com.torin.manager.jpa.repository.OperationRepository;
import com.torin.manager.jpa.repository.OutboxRepository;
import com.torin.manager.jpa.repository.SessionsRepository;
import com.torin.manager.jpa.repository.WorkerRepository;
import com.torin.manager.jpa.service.OperationService;

import jakarta.persistence.EntityManager;

@RecordApplicationEvents
public class OperationServiceTest extends AbstractPostgresIT {
        @Autowired
        OperationRepository operationRepository;

        @Autowired
        SessionsRepository sessionsRepository;

        @Autowired
        HandlerRepository handlerRepository;

        @Autowired
        WorkerRepository workerRepository;

        @Autowired
        HandlerRoutingRepository handlerRoutingRepository;

        @Autowired
        EntityManager entityManager;

        @Autowired
        OutboxRepository outboxRepository;

        @Autowired
        OperationService operationService;

        @Autowired
        ApplicationEvents applicationEvents;

        TimeBasedEpochGenerator UUIDv7 = Generators.timeBasedEpochGenerator();

        @Transactional
        @CsvSource({
                        "RUNNING, STARTING, RUNNING, START_HANDLER",
                        "STOPPED, STOPPING, CANCELLING, START_HANDLER",
                        "STOPPED,STOPPED, RUNNING, CREATE_SESSION"
        })
        @ParameterizedTest
        void shouldTimeout(HandlerDesiredState desiredState, HandlerActualState actualState,
                        OperationStatus status, OperationType type) {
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
                handler.setActualState(actualState);
                handler.setDesiredState(desiredState);
                handlerRepository.save(handler);

                HandlerRouting routing = new HandlerRouting();
                routing.setHandler(handler);
                routing.setWorker(worker);
                handlerRoutingRepository.save(routing);

                Operation operation = new Operation();
                operation.setId(UUIDv7.generate());
                operation.setType(type);
                operation.setStatus(status);
                operation.setHandlerId(handler.getId());
                operation.setWorkerId(worker.getWorkerId());
                operation.setDeadlineAt(Instant.EPOCH);
                operationRepository.save(operation);
                entityManager.flush();
                entityManager.clear();

                assertThat(operationRepository
                                .findExpiredOperationIdsByStatus(
                                                List.of(OperationStatus.RUNNING, OperationStatus.CANCELLING).stream()
                                                                .map(OperationStatus::name).toList()))
                                .hasSize(1);

                operationService.timeout();

                if (type == OperationType.START_HANDLER) {
                        if (status == OperationStatus.RUNNING) {
                                Operation result = operationRepository.findById(operation.getId()).get();
                                assertThat(result).extracting(Operation::getStatus)
                                                .isEqualTo(OperationStatus.CANCELLING);
                                assertThat(handlerRepository.findById(handler.getId())).isPresent()
                                                .get().extracting(Handler::getActualState)
                                                .isEqualTo(HandlerActualState.STOPPING);

                                List<OutboxMessage> outboxMessages = outboxRepository.findAll();
                                assertThat(outboxMessages).isNotEmpty();
                                assertThat(applicationEvents.stream(UiEvent.class)).extracting(UiEvent::type)
                                                .containsExactly(EventType.HANDLER_STOPPING);
                        }
                        if (status == OperationStatus.CANCELLING) {
                                assertThat(operationRepository.findById(operation.getId())).isPresent()
                                                .get().extracting(Operation::getStatus)
                                                .isEqualTo(OperationStatus.TIMED_OUT);
                                assertThat(handlerRepository.findById(handler.getId())).isPresent()
                                                .get().extracting(Handler::getActualState)
                                                .isEqualTo(HandlerActualState.LOST);

                                assertThat(outboxRepository.findAll()).isEmpty();
                        }
                } else if (type == OperationType.CREATE_SESSION) {
                        assertThat(operationRepository.findById(operation.getId())).isPresent().get()
                                        .extracting(Operation::getStatus).isEqualTo(OperationStatus.CANCELLING);
                        assertThat(outboxRepository.findAll()).isNotEmpty();
                        assertThat(applicationEvents.stream(UiEvent.class)).extracting(UiEvent::type)
                                        .containsExactly(EventType.SESSION_CANCELLING);
                }
        }

}
