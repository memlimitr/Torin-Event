package com.torin.manager.service.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerDesiredState;
import com.torin.manager.dto.OperationStatus;
import com.torin.manager.dto.OperationType;
import com.torin.manager.dto.WorkerStatus;
import com.torin.manager.dto.WriterStatus;
import com.torin.manager.jpa.common.UiEventPublisher;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Operation;
import com.torin.manager.jpa.entity.Session;
import com.torin.manager.jpa.entity.Worker;
import com.torin.manager.jpa.entity.Writer;
import com.torin.manager.jpa.repository.HandlerRepository;
import com.torin.manager.jpa.repository.HandlerRoutingRepository;
import com.torin.manager.jpa.repository.OperationRepository;
import com.torin.manager.jpa.repository.SessionsRepository;
import com.torin.manager.jpa.repository.WorkerRepository;
import com.torin.manager.jpa.repository.WriterRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.util.List;

@EmbeddedKafka(partitions = 1, topics = "${kafka.events.topic.name}")
public class EventServiceTest extends AbstractKafkaPostgresIT {

    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    WorkerRepository workerRepository;

    @Autowired
    SessionsRepository sessionsRepository;

    @Autowired
    HandlerRepository handlerRepository;

    @Autowired
    HandlerRoutingRepository handlerRoutingRepository;

    @Autowired
    WriterRepository writerRepository;

    @Autowired
    OperationRepository operationRepository;

    @MockitoBean
    UiEventPublisher publisher;

    TimeBasedEpochGenerator UUIDv7 = Generators.timeBasedEpochGenerator();

    @Value("${kafka.events.topic.name}")
    String eventTopic;

    @AfterEach
    void cleanup() {
        handlerRoutingRepository.deleteAll();
        handlerRepository.deleteAll();
        sessionsRepository.deleteAll();
        workerRepository.deleteAll();
        writerRepository.deleteAll();
        operationRepository.deleteAll();
    }

    @Test
    void shouldRegisteredWorker() {
        String message = """
                {
                    "type": "REGISTERED_WORKER",
                    "payload": {
                        "EventId": "550e8400-e29b-41d4-a716-446655440000",
                        "WorkerId": "worker-1",
                        "Hostname": "internal",
                        "Capacity": 5,
                        "OccurredAt": "2026-07-01T14:00:00Z"
                    }
                }
                """;
        kafkaTemplate.send(eventTopic, message).join();

        await()
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    assertThat(workerRepository.findById("worker-1")).isPresent().get().extracting(Worker::getStatus)
                            .isEqualTo(WorkerStatus.ONLINE);
                    verify(publisher).publish(argThat(event -> event.type() == EventType.WORKER_ONLINE));
                });
    }

    @Test
    void shouldOnlinedWorker() {
        String phone = "79999999999";
        String phone2 = "79999999992";
        String workerId = "worker-1";

        Worker worker = new Worker();
        worker.setWorkerId(workerId);
        worker.setStatus(WorkerStatus.OFFLINE);
        worker.setCapacity(5);
        worker.setHostname("internal");
        workerRepository.save(worker);

        Session session = new Session();
        session.setPhone(phone);
        Session session2 = new Session();
        session2.setPhone(phone2);
        sessionsRepository.saveAll(List.of(session, session2));

        Handler handler = new Handler();
        handler.setApiId(123L);
        handler.setHash("hash");
        handler.setPhone(phone);
        handler.setActualState(HandlerActualState.RUNNING);
        handler.setDesiredState(HandlerDesiredState.RUNNING);

        Handler handler2 = new Handler();
        handler2.setApiId(456L);
        handler2.setHash("hash2");
        handler2.setPhone(phone2);
        handler2.setActualState(HandlerActualState.STOPPED);
        handler2.setDesiredState(HandlerDesiredState.STOPPED);
        handlerRepository.saveAll(List.of(handler, handler2));

        HandlerRouting routing = new HandlerRouting();
        routing.setHandler(handler);
        routing.setWorker(worker);
        handlerRoutingRepository.save(routing);

        assertThat(workerRepository.findById(workerId)).isPresent();

        String message = """
                {
                    "type": "HEARTBEAT_WORKER",
                    "payload": {
                        "EventId": "551e8400-e29b-41d4-a716-446655450000",
                        "WorkerId": "%s",
                        "Handlers": [
                            {
                                "HandlerId": %s
                            }
                        ],
                        "OccurredAt": "2026-07-01T14:00:00Z"
                    }
                }
                """.formatted(workerId, handler2.getId());
        kafkaTemplate.send(eventTopic, message).join();

        await()
                .pollInterval(Duration.ofSeconds(1))
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    assertThat(workerRepository.findById(workerId)).isPresent().get().extracting(Worker::getStatus)
                            .isEqualTo(WorkerStatus.ONLINE);

                    Handler resultHandler = handlerRepository.findById(handler.getId()).orElseThrow();
                    assertThat(resultHandler.getActualState()).isEqualTo(HandlerActualState.STOPPED);
                    assertThat(resultHandler.getDesiredState()).isEqualTo(HandlerDesiredState.STOPPED);
                    Handler resultHandler2 = handlerRepository.findById(handler2.getId()).orElseThrow();

                    assertThat(resultHandler2.getActualState()).isEqualTo(HandlerActualState.RUNNING);
                    assertThat(resultHandler2.getDesiredState()).isEqualTo(HandlerDesiredState.RUNNING);

                    assertThat(handlerRoutingRepository.findById(handler2.getId())).isPresent();
                    assertThat(handlerRoutingRepository.findById(handler.getId())).isEmpty();

                    verify(publisher, times(4)).publish(any());
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.WORKER_ONLINE));
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.NOTIFICATION));
                    verify(publisher, times(1))
                            .publish(argThat(event -> event.type() == EventType.HANDLER_MULTIPLE_RUNNING));
                    verify(publisher, times(1))
                            .publish(argThat(event -> event.type() == EventType.HANDLER_MULTIPLE_STOPPED));
                });
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void shouldOnlineWriter(boolean hasWriter) {

        if (hasWriter) {
            Writer writer = new Writer();
            writer.setWriterId("writer-1");
            writer.setStatus(WriterStatus.OFFLINE);

            writerRepository.save(writer);
        }
        String message = """
                {
                    "type": "HEARTBEAT_WRITER",
                    "payload": {
                        "eventId": "550e8400-e29b-41d4-a716-446655440000",
                        "writerId": "writer-1",
                        "occurredAt": "2026-07-01T14:00:00Z"
                    }
                }
                """;
        kafkaTemplate.send(eventTopic, message).join();

        await()
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    assertThat(writerRepository.findById("writer-1")).isPresent().get().extracting(Writer::getStatus)
                            .isEqualTo(WriterStatus.ONLINE);
                    verify(publisher, times(2)).publish(any());
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.WRITER_ONLINE));
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.NOTIFICATION));
                });
    }

    @ParameterizedTest
    @CsvSource({
            "RUNNING, COMPLETED",
            "CANCELLING, CANCELLED"
    })
    void shouldHandlerStopped(OperationStatus oldStatus, OperationStatus newStatus) {

        String phone = "79999999999";
        String workerId = "worker-1";

        Worker worker = new Worker();
        worker.setWorkerId(workerId);
        worker.setStatus(WorkerStatus.OFFLINE);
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
        handler.setActualState(HandlerActualState.STOPPING);
        handler.setDesiredState(HandlerDesiredState.STOPPED);

        handlerRepository.save(handler);

        HandlerRouting routing = new HandlerRouting();
        routing.setHandler(handler);
        routing.setWorker(worker);
        handlerRoutingRepository.save(routing);

        Operation operation = new Operation();
        operation.setId(UUIDv7.generate());
        operation.setType(OperationType.STOP_HANDLER);
        operation.setStatus(oldStatus);
        operation.setHandlerId(handler.getId());
        operation.setWorkerId(worker.getWorkerId());
        operationRepository.save(operation);

        String message = """
                {
                    "type": "HANDLER_STOPPED",
                    "payload": {
                        "EventId": "550e8400-e29b-41d4-a716-446655440000",
                        "OperationId": "%s",
                        "HandlerId": "%s",
                        "WorkerId": "%s",
                        "occurredAt": "2026-07-01T14:00:00Z"
                    }
                }
                """.formatted(operation.getId(), handler.getId(), workerId);
        kafkaTemplate.send(eventTopic, message).join();

        await()
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    assertThat(handlerRoutingRepository.findById(handler.getId())).isEmpty();
                    Handler handlerResult = handlerRepository.findById(handler.getId()).orElseThrow();
                    assertThat(handlerResult.getActualState()).isEqualTo(HandlerActualState.STOPPED);
                    assertThat(operationRepository.findById(operation.getId())).isPresent().get()
                            .extracting(Operation::getStatus).isEqualTo(newStatus);
                    assertThat(handlerResult.getDesiredState()).isEqualTo(HandlerDesiredState.STOPPED);
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.HANDLER_STOPPED));
                });
    }

    @Test
    void shouldHandlerFailed() {

        String phone = "79999999999";
        String workerId = "worker-1";

        Worker worker = new Worker();
        worker.setWorkerId(workerId);
        worker.setStatus(WorkerStatus.OFFLINE);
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
        handler.setActualState(HandlerActualState.STARTING);
        handler.setDesiredState(HandlerDesiredState.RUNNING);

        handlerRepository.save(handler);

        HandlerRouting routing = new HandlerRouting();
        routing.setHandler(handler);
        routing.setWorker(worker);
        handlerRoutingRepository.save(routing);

        Operation operation = new Operation();
        operation.setId(UUIDv7.generate());
        operation.setType(OperationType.STOP_HANDLER);
        operation.setStatus(OperationStatus.RUNNING);
        operation.setHandlerId(handler.getId());
        operation.setWorkerId(worker.getWorkerId());
        operationRepository.save(operation);

        String message = """
                {
                    "type": "HANDLER_FAILED",
                    "payload": {
                        "EventId": "550e8400-e29b-41d4-a716-446655440000",
                        "OperationId": "%s",
                        "HandlerId": "%s",
                        "WorkerId": "%s",
                        "Error": "This is ERROR!!!",
                        "occurredAt": "2026-07-01T14:00:00Z"
                    }
                }
                """.formatted(operation.getId(), handler.getId(), workerId);
        kafkaTemplate.send(eventTopic, message).join();

        await()
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    assertThat(handlerRoutingRepository.findById(handler.getId())).isEmpty();
                    Handler handlerResult = handlerRepository.findById(handler.getId()).orElseThrow();
                    assertThat(handlerResult.getActualState()).isEqualTo(HandlerActualState.FAILED);
                    Operation operationResult = operationRepository.findById(operation.getId()).orElseThrow();
                    assertThat(operationResult.getStatus()).isEqualTo(OperationStatus.FAILED);
                    assertThat(operationResult.getError()).isNotNull();

                    assertThat(handlerResult.getDesiredState()).isEqualTo(HandlerDesiredState.RUNNING);
                    verify(publisher, times(2)).publish(any());
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.HANDLER_FAILED));
                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.NOTIFICATION));
                });
    }

    @Test
    void shouldSessionSuccess() {

        String phone = "79999999999";
        String workerId = "worker-1";

        Worker worker = new Worker();
        worker.setWorkerId(workerId);
        worker.setStatus(WorkerStatus.OFFLINE);
        worker.setCapacity(5);
        worker.setHostname("internal");
        workerRepository.save(worker);

        Session session = new Session();
        session.setPhone(phone);
        sessionsRepository.save(session);

        Operation operation = new Operation();
        operation.setId(UUIDv7.generate());
        operation.setType(OperationType.CREATE_SESSION);
        operation.setStatus(OperationStatus.RUNNING);
        operation.setWorkerId(worker.getWorkerId());
        operationRepository.save(operation);

        String message = """
                {
                    "type": "SESSION_SUCCESS",
                    "payload": {
                        "EventId": "550e8400-e29b-41d4-a716-446655440000",
                        "OperationId": "%s",
                        "Type": "SESSION_SUCCESS",
                        "Stage": null,
                        "Message": "Authorization success!"
                    }
                }
                """.formatted(operation.getId());
        kafkaTemplate.send(eventTopic, message).join();

        await()
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    Operation operationResult = operationRepository.findById(operation.getId()).orElseThrow();
                    assertThat(operationResult.getStatus()).isEqualTo(OperationStatus.COMPLETED);
                    assertThat(operationResult.getMessage()).isEqualTo("Authorization success!");

                    verify(publisher, times(1)).publish(argThat(event -> event.type() == EventType.SESSION_SUCCESS));
                });
    }
}
