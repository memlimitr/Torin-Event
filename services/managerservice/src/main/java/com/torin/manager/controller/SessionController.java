package com.torin.manager.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.torin.manager.dto.OperationSessionDTO;
import com.torin.manager.dto.ResponseSessionDTO;
import com.torin.manager.dto.SessionDTO;
import com.torin.manager.dto.SessionModalDTO;
import com.torin.manager.jpa.service.OperationService;
import com.torin.manager.jpa.service.SessionCommandService;
import com.torin.manager.jpa.service.SessionsService;

@RestController
@RequestMapping("/api/v1/sessions")
public class SessionController {

    private final SessionCommandService sessionCommandService;
    private final SessionsService sessionsService;
    private final OperationService operationService;

    public SessionController(SessionCommandService sessionCommandService, SessionsService sessionsService,
            OperationService operationService) {
        this.sessionCommandService = sessionCommandService;
        this.sessionsService = sessionsService;
        this.operationService = operationService;
    }

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public UUID start(@RequestBody SessionModalDTO sessionModalDTO) {
        return sessionCommandService.start(sessionModalDTO);
    }

    @PostMapping("/stop")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public UUID stop() {
        return sessionCommandService.stop();
    }

    @PostMapping("/response")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void response(@RequestBody ResponseSessionDTO responseSessionDTO) {
        sessionCommandService.sessionResponse(responseSessionDTO);
    }

    @GetMapping("/free-sessions")
    public List<SessionDTO> findFreeSessions() {
        return sessionsService.findFreeSession();
    }

    @GetMapping("/active-stage")
    public OperationSessionDTO getActiveStage() {
        return operationService.findActiveSessionStage();
    }
}
