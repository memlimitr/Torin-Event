package com.torin.manager.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.torin.manager.dto.HandlerCategory;
import com.torin.manager.dto.HandlerDto;
import com.torin.manager.dto.HandlerViewDto;
import com.torin.manager.jpa.service.HandlerCommandService;
import com.torin.manager.jpa.service.HandlerService;

@RestController
@RequestMapping("api/v1/handlers")
public class HandlersController {
    private final HandlerService handlerService;
    private final HandlerCommandService handlerCommandService;

    public HandlersController(HandlerService handlerService, HandlerCommandService handlerCommandService) {
        this.handlerService = handlerService;
        this.handlerCommandService = handlerCommandService;
    }

    @PostMapping("/{id}/start")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public UUID start(@PathVariable Long id) {
        return handlerCommandService.start(id);
    }

    @PostMapping("/{id}/stop")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public UUID stop(@PathVariable Long id) {
        return handlerCommandService.stop(id);
    }

    @GetMapping("/all-with-routing")
    public List<HandlerViewDto> getAllWithRouting() {
        return handlerService.findAllWithRouting();
    }

    @GetMapping("/count-group/min")
    public Long getIdHandlerByMinCountGroup() {
        return handlerService.findIdByMinCountGroupParseGroup();
    }

    @GetMapping("/{id}")
    public HandlerDto getHandlersById(@PathVariable Long id) {
        return handlerService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HandlerDto addHandler(@RequestBody HandlerDto handlerDto) {
        return handlerService.addHandler(handlerDto);
    }

    @DeleteMapping("/{id}")
    public void handlersDeleteById(@PathVariable Long id) {
        handlerService.deleteById(id);
    }

    @GetMapping("/by-category")
    public List<Long> getAllHandlersId(@RequestParam HandlerCategory category) {
        return handlerService.getAllIdByCategory(category);
    }

    @PutMapping("/{id}")
    public HandlerDto putHandlers(@PathVariable Long id,
            @RequestBody HandlerDto handlerDto) {
        return handlerService.updateHandler(id, handlerDto);
    }
}
