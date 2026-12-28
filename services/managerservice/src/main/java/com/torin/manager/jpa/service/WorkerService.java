package com.torin.manager.jpa.service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.dto.EventType;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerLease;
import com.torin.manager.dto.NotificationsDto;
import com.torin.manager.dto.WorkerStatus;
import com.torin.manager.event.UiEvent;
import com.torin.manager.event.WorkerHeartbeatEvent;
import com.torin.manager.event.WorkerRegisteredEvent;
import com.torin.manager.event.data.HandlerUpdateStatusData;
import com.torin.manager.event.data.WorkerData;
import com.torin.manager.event.data.WorkerLostData;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.HandlerRouting;
import com.torin.manager.jpa.entity.Worker;
import com.torin.manager.jpa.port.HandlerPort;
import com.torin.manager.jpa.port.HandlerRoutingPort;
import com.torin.manager.jpa.port.WorkerPort;

@Service
public class WorkerService {

        private static final Duration WORKER_TIMEOUT = Duration.ofSeconds(60);

        private final WorkerPort workerPort;
        private final HandlerRoutingPort handlerRoutingPort;
        private final HandlerPort handlerPort;
        private final UIEventFactory uiEventFactory;
        private final ApplicationEventPublisher publisher;
        private final NotificationsService notificationsService;

        public WorkerService(
                        WorkerPort workerPort,
                        HandlerRoutingPort routingPort,
                        HandlerPort handlerPort,
                        NotificationsService notificationsService, UIEventFactory uiEventFactory,
                        ApplicationEventPublisher publisher) {
                this.workerPort = workerPort;
                this.handlerRoutingPort = routingPort;
                this.handlerPort = handlerPort;
                this.notificationsService = notificationsService;
                this.publisher = publisher;
                this.uiEventFactory = uiEventFactory;
        }

        @Transactional(readOnly = true)
        public long getOnlineWorkers() {
                return workerPort.countByStatus(WorkerStatus.ONLINE);
        }

        @Transactional
        public void registerWorker(WorkerRegisteredEvent event) {
                WorkerUpdate workerUpd = updateRegisterWorker(event);
                if (workerUpd.shouldPublishOnline()) {
                        NotificationsDto notif = notificationsService.addNotifications(EventType.WORKER_ONLINE,
                                        workerUpd.worker().getWorkerId());
                        UiEvent uiEventWorker = uiEventFactory.create(
                                        EventType.WORKER_ONLINE,
                                        new WorkerData(workerUpd.worker.getWorkerId(),
                                                        workerUpd.worker.getHostname()));
                        UiEvent uiEventNotif = uiEventFactory.create(
                                        EventType.NOTIFICATION,
                                        notif);
                        publisher.publishEvent(uiEventWorker);
                        publisher.publishEvent(uiEventNotif);
                }
        }

        @Transactional
        public void handleHeartbeat(WorkerHeartbeatEvent heartbeat) {
                Optional<Worker> workerOp = workerPort.findByWorkerIdForUpdate(heartbeat.workerId());
                if (workerOp.isPresent()) {
                        Worker worker = workerOp.get();

                        boolean wasOffline = worker.getStatus() == WorkerStatus.OFFLINE;
                        worker.setStatus(WorkerStatus.ONLINE);
                        worker.setLastHeartbeat(Instant.now());
                        worker.setActiveHandlers(heartbeat.handlers().size());

                        Set<Long> actualHandlerIds = heartbeat.handlers()
                                        .stream()
                                        .map(HandlerLease::handlerId)
                                        .collect(Collectors.toSet());
                        synchronizeRouting(worker, actualHandlerIds);
                        if (wasOffline) {
                                NotificationsDto notif = notificationsService.addNotifications(EventType.WORKER_ONLINE,
                                                heartbeat.workerId());
                                UiEvent uiEventWorker = uiEventFactory.create(
                                                EventType.WORKER_ONLINE,
                                                new WorkerData(worker.getWorkerId(),
                                                                worker.getHostname()));
                                UiEvent uiEventNotif = uiEventFactory.create(
                                                EventType.NOTIFICATION, notif);

                                publisher.publishEvent(uiEventNotif);
                                publisher.publishEvent(uiEventWorker);
                        }
                }
        }

        @Transactional
        public void markOffline() {
                Instant deadline = Instant.now().minus(WORKER_TIMEOUT);
                List<Worker> workers = workerPort.findByStatusAndLastHeartbeatBefore(WorkerStatus.ONLINE, deadline);
                for (Worker worker : workers) {
                        if (worker.getStatus() != WorkerStatus.ONLINE) {
                                return;
                        }

                        if (worker.getLastHeartbeat().isAfter(deadline)) {
                                return;
                        }

                        worker.setStatus(WorkerStatus.OFFLINE);

                        worker.setActiveHandlers(0);
                        List<Long> lostedIds = markLost(worker.getWorkerId());
                        NotificationsDto notif = notificationsService.addNotifications(EventType.WORKER_OFFLINE,
                                        worker.getWorkerId());
                        UiEvent uiEventWorker = uiEventFactory.create(EventType.WORKER_OFFLINE,
                                        new WorkerLostData(worker.getWorkerId(), lostedIds));
                        UiEvent uiEventNotif = uiEventFactory.create(
                                        EventType.NOTIFICATION, notif);

                        publisher.publishEvent(uiEventNotif);
                        publisher.publishEvent(uiEventWorker);
                }
        }

        private void synchronizeRouting(Worker worker, Set<Long> actualHandlerIds) {

                Set<Long> existingHandlerRoutingAll = handlerRoutingPort
                                .findExistingHandlerIdByHandlerIdIn(actualHandlerIds,
                                                List.of(HandlerActualState.STARTING, HandlerActualState.STOPPING))
                                .stream()
                                .collect(Collectors.toSet());

                Set<Long> existingHandlerRoutingByWorkerId = handlerRoutingPort
                                .findHandlerByWorkerId(worker.getWorkerId(),
                                                List.of(HandlerActualState.STARTING, HandlerActualState.STOPPING))
                                .stream().map(Handler::getId)
                                .collect(Collectors.toSet());

                Set<Long> added = new HashSet<>(actualHandlerIds);

                added.removeAll(existingHandlerRoutingAll);

                Set<Long> removed = new HashSet<>(existingHandlerRoutingByWorkerId);

                removed.removeAll(actualHandlerIds);

                addRouting(worker, added);
                removeRouting(removed);

                List<Long> updatedIdsRunning = handlerPort.updateStatesToRunning(actualHandlerIds);

                List<Long> updatedIdsStopped = handlerPort.updateStatesToStopped(removed);

                if (!updatedIdsRunning.isEmpty()) {
                        UiEvent uiEvent = uiEventFactory
                                        .create(EventType.HANDLER_MULTIPLE_RUNNING,
                                                        new HandlerUpdateStatusData(worker.getWorkerId(),
                                                                        updatedIdsRunning));
                        publisher.publishEvent(uiEvent);
                }

                if (!updatedIdsStopped.isEmpty()) {
                        UiEvent uiEvent = uiEventFactory.create(EventType.HANDLER_MULTIPLE_STOPPED,
                                        new HandlerUpdateStatusData(worker.getWorkerId(), updatedIdsStopped));
                        publisher.publishEvent(uiEvent);
                }
        }

        private void addRouting(Worker worker, Set<Long> handlerIds) {
                for (var handlerId : handlerIds) {
                        HandlerRouting routing = new HandlerRouting();
                        Handler handler = handlerPort.getReference(handlerId);
                        routing.setHandler(handler);
                        routing.setWorker(worker);
                        handlerRoutingPort.persist(routing);
                }
        }

        private void removeRouting(Set<Long> handlerIds) {
                for (var handlerId : handlerIds) {
                        Handler handler = handlerPort.getReference(handlerId);
                        handler.setHandlerRouting(null);

                        handlerRoutingPort.deleteById(handlerId);
                }
        }

        private List<Long> markLost(String workerId) {
                List<Handler> handlers = handlerRoutingPort.findHandlerByWorkerId(workerId,
                                List.of(HandlerActualState.STARTING, HandlerActualState.STOPPING));
                for (Handler handler : handlers) {
                        handler.setActualState(HandlerActualState.LOST);
                }
                return handlers.stream().map(Handler::getId).toList();
        }

        private WorkerUpdate updateRegisterWorker(WorkerRegisteredEvent event) {
                Optional<Worker> workerOp = workerPort.findByWorkerIdForUpdate(event.workerId());

                Instant now = Instant.now();

                if (workerOp.isPresent()) {
                        Worker worker = workerOp.get();

                        boolean wasOffline = worker.getStatus() == WorkerStatus.OFFLINE;
                        worker.setHostname(event.hostname());
                        worker.setCapacity(event.capacity());
                        worker.setStatus(WorkerStatus.ONLINE);
                        worker.setLastHeartbeat(now);

                        return new WorkerUpdate(worker, wasOffline);
                }

                Worker worker = new Worker();

                worker.setWorkerId(event.workerId());
                worker.setHostname(event.hostname());
                worker.setCapacity(event.capacity());
                worker.setActiveHandlers(0);
                worker.setStatus(WorkerStatus.ONLINE);
                worker.setLastHeartbeat(now);

                workerPort.persist(worker);

                return new WorkerUpdate(worker, true);
        }

        private record WorkerUpdate(
                        Worker worker,
                        boolean shouldPublishOnline) {
        }

}
