package com.torin.manager.jpa.service;

import java.time.Instant;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.InvalidRequestException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.TaskChatDto;
import com.torin.manager.jpa.entity.TaskChat;
import com.torin.manager.jpa.port.TaskChatPort;
import com.torin.manager.service.MapperService;

@Service
public class TaskChatsService {

    private TaskChatPort taskChatPort;

    private MapperService mapperService;

    public TaskChatsService(TaskChatPort taskChatPort, MapperService mapperService) {
        this.taskChatPort = taskChatPort;
        this.mapperService = mapperService;
    }

    @Transactional
    public void deleteById(Long id) {
        taskChatPort.deleteById(id);
    }

    @Transactional
    public void deleteByIdChat(Long idChat) {
        taskChatPort.deleteByIdChat(idChat);
    }

    @Transactional(readOnly = true)
    public TaskChatDto findByIdChat(Long idChat) {
        return taskChatPort.findByIdChat(idChat).map(mapperService::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("TaskChat not found"));
    }

    @Transactional
    public TaskChatDto updateTaskChats(Long id, TaskChatDto taskChatDto) {
        if (!Objects.equals(taskChatDto.getId(), id)) {
            throw new InvalidRequestException("ID mismatch");
        }
        TaskChat taskChat = taskChatPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TaskChat not found with id: " + id));
        mapperService.updateEntity(taskChat, taskChatDto);
        return mapperService.toDto(taskChat);
    }

    @Transactional
    public int updateTaskChatsDateParse(Long idChat, Instant dateParseUser) {
        if (dateParseUser == null) {
            throw new InvalidRequestException("ParseUserDate not must be is null");
        }
        return taskChatPort.updateLastParseUser(idChat, dateParseUser);
    }

    @Transactional
    public TaskChatDto addTaskChats(TaskChatDto taskChatDto) {
        if (taskChatDto.getId() != null) {
            throw new InvalidRequestException("ID must be null for new entity");
        }
        TaskChat entity = mapperService.toNewEntity(taskChatDto);
        taskChatPort.persist(entity);
        return mapperService.toDto(entity);
    }
}
