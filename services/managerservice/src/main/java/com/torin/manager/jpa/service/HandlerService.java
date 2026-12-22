package com.torin.manager.jpa.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.InvalidRequestException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.HandlerActualState;
import com.torin.manager.dto.HandlerCategory;
import com.torin.manager.dto.HandlerDto;
import com.torin.manager.dto.HandlerViewDto;
import com.torin.manager.jpa.entity.Handler;
import com.torin.manager.jpa.port.HandlerPort;
import com.torin.manager.service.MapperService;

@Service
public class HandlerService {

    private final HandlerPort handlerPort;

    private final MapperService mapperService;

    public HandlerService(HandlerPort handlerPort, MapperService mapperService) {
        this.handlerPort = handlerPort;
        this.mapperService = mapperService;
    }

    @Transactional(readOnly = true)
    public List<HandlerViewDto> findAllWithRouting() {
        return handlerPort.findAllWithRouting().stream().map(handler -> {
            HandlerViewDto handlerView = mapperService.toDtoView(handler);
            if (handler.getActualState() == HandlerActualState.STOPPING ||
                    handler.getActualState() == HandlerActualState.STARTING) {
                handlerView.setOperationInProgress(true);
            } else {
                handlerView.setOperationInProgress(false);
            }
            return handlerView;
        }).toList();
    }

    @Transactional(readOnly = true)
    public HandlerDto findById(Long id) {
        Handler handler = handlerPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Handler not found: " + id));
        return mapperService.toDto(handler);
    }

    @Transactional
    public HandlerDto addHandler(HandlerDto handlerDto) {
        if (handlerDto.getId() != null) {
            throw new InvalidRequestException("ID must be null for new entity");
        }
        Handler handler = mapperService.toEntity(handlerDto);
        handlerPort.persist(handler);
        return mapperService.toDto(handler);
    }

    @Transactional
    public void deleteById(Long id) {
        handlerPort.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Long> getAllIdByCategory(HandlerCategory category) {
        return handlerPort.findAllByCategory(category)
                .stream()
                .map(handler -> handler.getId()).toList();
    }

    @Transactional
    public HandlerDto updateHandler(Long id, HandlerDto handlerDto) {
        if (!Objects.equals(handlerDto.getId(), id)) {
            throw new InvalidRequestException("ID mismatch");
        }
        Handler handler = handlerPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Handler not found with id: " + id));
        mapperService.updateEntity(handler, handlerDto);
        return mapperService.toDto(handler);
    }

    @Transactional(readOnly = true)
    public Long findIdByMinCountGroupParseGroup() {
        return handlerPort.findIdByMinCountGroup(HandlerCategory.PARSE_GROUP)
                .orElseThrow(() -> new ResourceNotFoundException("Handler not found for MIN_GROUP"));
    }

    @Transactional 
    public int updateCountGroupByIdIncrement(Long id) {
        return handlerPort.updateCountGroupByIdIncrement(id);
    }

    @Transactional 
    public int updateCountGroupByIdDecrement(Long id) {
        return handlerPort.updateCountGroupByIdDecrement(id);
    }
}
