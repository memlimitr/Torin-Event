package com.torin.manager.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;

import com.torin.manager.dto.HandlerDto;
import com.torin.manager.dto.HandlerViewDto;
import com.torin.manager.dto.NotificationsDto;
import com.torin.manager.dto.SessionDTO;
import com.torin.manager.dto.TaskChatDto;
import com.torin.manager.dto.WordGroupAllDto;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.entity.Notification;
import com.torin.manager.jpa.entity.Session;
import com.torin.manager.jpa.entity.TaskChat;
import com.torin.manager.jpa.entity.WordGroupAll;

@Service
public class MapperService {

    public WordGroupAllDto toDto(WordGroupAll entity) {
        return new WordGroupAllDto(
                entity.getId(),
                entity.getIdGroup(),
                entity.getInfoGroup(),
                entity.getTitleGroup(),
                entity.getFindGroup(),
                entity.getHashGroup(),
                entity.getIdUserJoin(),
                entity.getType(),
                entity.getHandlersId(),
                entity.getLastHandle(),
                entity.getTotalSendRequest(),
                entity.getTotalDetectPrivate(),
                entity.getLinkedId(),
                entity.getParticipantsCount(),
                entity.getCreatedDate(),
                entity.getFlags(),
                entity.getFlags2(),
                entity.getUpdatedAt());
    }

    public WordGroupAll toNewEntity(WordGroupAllDto dto) {
        WordGroupAll wordGroupAll = new WordGroupAll();
        wordGroupAll.setFindGroup(dto.getFindGroup());
        wordGroupAll.setHashGroup(dto.getHashGroup());
        wordGroupAll.setType(dto.getType());
        return wordGroupAll;
    }

    public void updateEntity(WordGroupAll entity, WordGroupAllDto dto) {
        entity.setIdGroup(dto.getIdGroup());
        entity.setInfoGroup(dto.getInfoGroup());
        entity.setTitleGroup(dto.getTitleGroup());
        entity.setFindGroup(dto.getFindGroup());
        entity.setHashGroup(dto.getHashGroup());
        entity.setIdUserJoin(dto.getIdUserJoin());
        entity.setType(dto.getType());
        entity.setHandlersId(dto.getHandlersId());
        entity.setUpdatedAt(dto.getUpdatedAt());
        entity.setLastHandle(dto.getLastHandle());
        entity.setTotalSendRequest(dto.getTotalSendRequest());
        entity.setTotalDetectPrivate(dto.getTotalDetectPrivate());
        entity.setLinkedId(dto.getLinkedId());
        entity.setParticipantsCount(dto.getParticipantsCount());
        entity.setCreatedDate(dto.getCreatedDate());
        entity.setFlags(dto.getFlags());
        entity.setFlags2(dto.getFlags2());
    }

    public TaskChat toNewEntity(TaskChatDto dto) {
        TaskChat taskChat = new TaskChat();
        taskChat.setIdChat(dto.getIdChat());
        taskChat.setOffsetIdNewMessage(dto.getOffsetIdNewMessage());
        taskChat.setOffsetIdOldMessage(dto.getOffsetIdOldMessage());
        taskChat.setDateOfLastRecord(dto.getDateOfLastRecord());
        taskChat.setDateParseUser(dto.getDateParseUser());
        return taskChat;
    }

    public TaskChatDto toDto(TaskChat entity) {
        return new TaskChatDto(
                entity.getId(),
                entity.getIdChat(),
                entity.getOffsetIdNewMessage(),
                entity.getOffsetIdOldMessage(),
                entity.getDateParseUser(),
                entity.getDateOfLastRecord(),
                entity.getUpdatedAt());
    }

    public void updateEntity(TaskChat entity, TaskChatDto dto) {
        entity.setIdChat(dto.getIdChat());
        entity.setOffsetIdNewMessage(dto.getOffsetIdNewMessage());
        entity.setOffsetIdOldMessage(dto.getOffsetIdOldMessage());
        entity.setDateOfLastRecord(dto.getDateOfLastRecord());
        entity.setDateParseUser(dto.getDateParseUser());
    }

    public HandlerDto toDto(Handler entity) {
        return new HandlerDto(
                entity.getId(),
                entity.getApiId(),
                entity.getHash(),
                entity.getPhone(),
                entity.getDirectoryForUserPhoto(),
                entity.getDirectoryForMedia(),
                entity.getCategory(),
                entity.getCountGroup(),
                entity.getNameHandler(),
                entity.getDesiredState(),
                entity.getActualState(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public HandlerViewDto toDtoView(Handler entity) {
        return new HandlerViewDto(
                entity.getId(),
                entity.getApiId(),
                entity.getHash(),
                entity.getPhone(),
                entity.getDirectoryForUserPhoto(),
                entity.getDirectoryForMedia(),
                entity.getCategory(),
                entity.getCountGroup(),
                entity.getNameHandler(),
                entity.getHandlerRouting() == null ? null : entity.getHandlerRouting().getWorker().getWorkerId(),
                entity.getDesiredState(),
                entity.getActualState(),
                false,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getHandlerRouting() == null ? null : entity.getHandlerRouting().getCreatedAt());
    }

    public Handler toEntity(HandlerDto dto) {
        Handler handler = new Handler();
        handler.setApiId(dto.getApiId());
        handler.setHash(dto.getHash());
        handler.setCategory(dto.getCategory());
        handler.setDirectoryForMedia(dto.getDirectoryForMedia());
        handler.setDirectoryForUserPhoto(dto.getDirectoryForUserPhoto());
        handler.setNameHandler(dto.getNameHandler());
        handler.setPhone(dto.getPhone());
        return handler;
    }

    public void updateEntity(Handler entity, HandlerDto dto) {
        entity.setApiId(dto.getApiId());
        entity.setHash(dto.getHash());
        entity.setCategory(dto.getCategory());
        entity.setCountGroup(dto.getCountGroup());
        entity.setDirectoryForMedia(dto.getDirectoryForMedia());
        entity.setDirectoryForUserPhoto(dto.getDirectoryForUserPhoto());
        entity.setNameHandler(dto.getNameHandler());
        entity.setPhone(dto.getPhone());
    }

    public Notification toEntity(NotificationsDto dto) {
        Notification notification = new Notification();
        notification.setType(dto.type());
        notification.setMessage(dto.message());
        return notification;
    }

    public NotificationsDto toDto(Notification entity) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String formattedDate = entity.getUpdatedAt().atZone(ZoneOffset.UTC).format(formatter);
        return new NotificationsDto(
                entity.getId(),
                entity.getType(),
                entity.getMessage(),
                formattedDate);
    }

    public SessionDTO toDto(Session entity) {
        return new SessionDTO(entity.getPhone(), entity.getUpdatedAt());
    }
}
