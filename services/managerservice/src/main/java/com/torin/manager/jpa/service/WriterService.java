package com.torin.manager.jpa.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.dto.EventType;
import com.torin.manager.dto.NotificationsDto;
import com.torin.manager.dto.WriterDto;
import com.torin.manager.dto.WriterStatus;
import com.torin.manager.event.UiEvent;
import com.torin.manager.event.WriterHeartbeatEvent;
import com.torin.manager.event.data.WriterData;
import com.torin.manager.jpa.common.UiEventPublisher;
import com.torin.manager.jpa.entity.Writer;
import com.torin.manager.jpa.port.WriterPort;

import tools.jackson.databind.JsonNode;

@Service
public class WriterService {
    private static final Duration WRITER_TIMEOUT = Duration.ofSeconds(60);
    private final WriterPort writerPort;
    private final UIEventFactory uiEventFactory;
    private final ApplicationEventPublisher publisher;
    private final UiEventPublisher uiEventPublisher;
    private final NotificationsService notificationsService;

    public WriterService(WriterPort writerPort, UIEventFactory uiEventFactory, ApplicationEventPublisher publisher,
            NotificationsService notificationsService,
            UiEventPublisher uiEventPublisher) {
        this.writerPort = writerPort;
        this.publisher = publisher;
        this.uiEventFactory = uiEventFactory;
        this.notificationsService = notificationsService;
        this.uiEventPublisher = uiEventPublisher;
    }

    @Transactional(readOnly = true)
    public List<WriterDto> activeWriters() {
        return writerPort.findAllByStatus(WriterStatus.ONLINE).stream()
                .map(entity -> new WriterDto(entity.getWriterId())).toList();
    }

    public void publishMetric(JsonNode data) {
        uiEventPublisher.publish(new UiEvent(EventType.WRITER_METRIC, data));
    }

    @Transactional
    public void expiredHeartbeat() {
        Instant deadline = Instant.now().minus(WRITER_TIMEOUT);
        List<Writer> writers = writerPort.findByStatusAndLastHeartbeatBefore(WriterStatus.ONLINE, deadline);
        for (Writer writer : writers) {
            writer.setStatus(WriterStatus.OFFLINE);
            NotificationsDto notif = notificationsService.addNotifications(EventType.WRITER_OFFLINE,
                    writer.getWriterId());
            UiEvent uiEventWriter = uiEventFactory.create(EventType.WRITER_OFFLINE,
                    new WriterData(writer.getWriterId()));
            UiEvent uiEventNotif = uiEventFactory.create(
                    EventType.NOTIFICATION, notif);

            publisher.publishEvent(uiEventWriter);
            publisher.publishEvent(uiEventNotif);
        }
    }

    @Transactional
    public void handleHeartbeat(WriterHeartbeatEvent event) {

        WriterUpdate update = updateWriter(event);

        if (update.shouldPublishOnline()) {
            NotificationsDto notif = notificationsService.addNotifications(EventType.WRITER_ONLINE, event.writerId());
            UiEvent uiEventWriter = uiEventFactory.create(
                    EventType.WRITER_ONLINE,
                    new WriterData(event.writerId()));
            UiEvent uiEventNotif = uiEventFactory.create(
                    EventType.NOTIFICATION, notif);

            publisher.publishEvent(uiEventWriter);
            publisher.publishEvent(uiEventNotif);
        }
    }

    private WriterUpdate updateWriter(WriterHeartbeatEvent event) {

        Optional<Writer> writerOpt = writerPort.findByWriterIdForUpdate(event.writerId());

        Instant now = Instant.now();

        if (writerOpt.isPresent()) {
            Writer writer = writerOpt.get();

            boolean shouldPublishOnline = writer.getStatus() == WriterStatus.OFFLINE;

            writer.setLastHeartbeat(now);
            writer.setStatus(WriterStatus.ONLINE);

            return new WriterUpdate(writer, shouldPublishOnline);
        }

        Writer writer = new Writer();

        writer.setWriterId(event.writerId());
        writer.setStatus(WriterStatus.ONLINE);
        writer.setLastHeartbeat(now);

        writerPort.persist(writer);

        return new WriterUpdate(writer, true);
    }

    private record WriterUpdate(Writer writer, Boolean shouldPublishOnline) {
    }
}
