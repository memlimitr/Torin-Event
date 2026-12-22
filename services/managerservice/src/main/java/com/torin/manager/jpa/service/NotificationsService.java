package com.torin.manager.jpa.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.InvalidRequestException;
import com.torin.manager.dto.EventType;
import com.torin.manager.dto.NotificationsDto;
import com.torin.manager.jpa.entity.Notification;
import com.torin.manager.jpa.port.NotificationsPort;
import com.torin.manager.service.MapperService;

@Service
public class NotificationsService {
    private final NotificationsPort notificationsPort;
    private final MapperService mapperService;

    public NotificationsService(NotificationsPort notificationsPort, MapperService mapperService) {
        this.notificationsPort = notificationsPort;
        this.mapperService = mapperService;
    }

    @Transactional
    public NotificationsDto addNotifications(EventType type, String id) {
        Notification notif = new Notification();
        switch (type) {
            case EventType.WRITER_ONLINE -> {
                notif.setMessage("Writer online: " + id);
                notif.setType("info");
            }
            case EventType.WRITER_OFFLINE -> {
                notif.setMessage("Writer offline: " + id);
                notif.setType("error");
            }
            case EventType.WORKER_ONLINE -> {
                notif.setMessage("Worker online: " + id);
                notif.setType("info");
            }
            case EventType.WORKER_OFFLINE -> {
                notif.setMessage("Worker offline: " + id);
                notif.setType("error");
            }
            case EventType.HANDLER_FAILED -> {
                notif.setMessage("Handler failed: " + id);
                notif.setType("error");
            }
            default -> throw new InvalidRequestException("Unsupported notifications type: " + type);
        }
        notificationsPort.persist(notif);
        return mapperService.toDto(notif);
    }

    @Transactional
    public int readNotifications(List<Long> ids) {
        return notificationsPort.markAsRead(ids);
    }

    @Transactional(readOnly = true)
    public List<NotificationsDto> getNotifications() {
        return notificationsPort.findByIsReadFalseOrderByUpdatedAtAsc().stream().map(mapperService::toDto).toList();
    }
}
