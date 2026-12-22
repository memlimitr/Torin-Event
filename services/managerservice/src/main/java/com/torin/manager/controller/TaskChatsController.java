package com.torin.manager.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.torin.manager.dto.PatchParseUserRequest;
import com.torin.manager.dto.TaskChatDto;
import com.torin.manager.jpa.service.TaskChatsService;

@RestController
@RequestMapping("api/v1/task-chats")
public class TaskChatsController {
    @Autowired
    private TaskChatsService taskChatsService;

    @GetMapping("/{idChat}")
    public TaskChatDto getTaskChatsByIdChat(@PathVariable Long idChat) {
        return taskChatsService.findByIdChat(idChat);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskChatDto postTaskChats(@RequestBody TaskChatDto taskChatDto) {
        return taskChatsService.addTaskChats(taskChatDto);
    }

    @PutMapping("/{id}")
    public TaskChatDto putTaskChats(@PathVariable Long id, @RequestBody TaskChatDto taskChatDto) {
        return taskChatsService.updateTaskChats(id, taskChatDto);
    }

    @PatchMapping("/{idChat}/date-parse-user")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateDateParseUser(@PathVariable Long idChat, @RequestBody PatchParseUserRequest request) {
        taskChatsService.updateTaskChatsDateParse(idChat, request.parseUser());
    }
}
