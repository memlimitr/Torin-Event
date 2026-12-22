package com.torin.manager.jpa.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.InvalidRequestException;
import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.WordGroupAllDto;
import com.torin.manager.jpa.entity.WordGroupAll;
import com.torin.manager.jpa.port.WordGroupAllPort;
import com.torin.manager.service.MapperService;

@Service
public class WordGroupAllService {

    private final WordGroupAllPort wordGroupAllPort;

    private final HandlerService handlerService;

    private final MapperService mapperService;

    public WordGroupAllService(WordGroupAllPort wordGroupAllPort, HandlerService handlerService,
            MapperService mapperService) {
        this.wordGroupAllPort = wordGroupAllPort;
        this.handlerService = handlerService;
        this.mapperService = mapperService;
    }

    @Transactional(readOnly = true)
    public WordGroupAllDto findByIdGroup(Long idGroup) {
        return wordGroupAllPort.findByIdGroup(idGroup)
                .map(wordGr -> mapperService.toDto(wordGr))
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + idGroup));
    }

    @Transactional(readOnly = true)
    public List<WordGroupAllDto> findBatchByHandlerId(Long handlersId, Long lastId, Long limit) {
        limit = Math.max(10, Math.min(limit, 100));
        return wordGroupAllPort.findBatchByHandlerId(handlersId, lastId, limit).stream()
                .map(wordGr -> mapperService.toDto(wordGr)).toList();
    }

    @Transactional(readOnly = true)
    public WordGroupAllDto findByIdGroupAndHandlersId(Long idGroup, Long handlersId) {
        return wordGroupAllPort.findOneByIdGroupAndHandlersId(idGroup, handlersId)
                .map(wordGr -> mapperService.toDto(wordGr)).orElseThrow(() -> new ResourceNotFoundException(
                        "Group not found with id: " + idGroup + " and handlersId: " + handlersId));
    }

    @Transactional(readOnly = true)
    public Optional<WordGroupAllDto> findById(Long id) {
        return wordGroupAllPort.findById(id).map(wordGr -> mapperService.toDto(wordGr));
    }

    @Transactional(readOnly = true)
    public WordGroupAllDto findByHashGroupAndHandlersId(String hashGroup, Long handlersId) {
        return wordGroupAllPort.findOneByHashGroupAndHandlersId(hashGroup, handlersId)
                .map(wordGr -> mapperService.toDto(wordGr)).orElseThrow(() -> new ResourceNotFoundException(
                        "Group not found with hash: " + hashGroup + " and handlersId: " + handlersId));
    }

    @Transactional
    public WordGroupAllDto addWordGroupAll(WordGroupAllDto wordGroupAllDto) {
        if (wordGroupAllDto.getId() != null) {
            throw new InvalidRequestException("ID must be null for new entity");
        }
        WordGroupAll wordGroupAll = mapperService.toNewEntity(wordGroupAllDto);
        wordGroupAllPort.persist(wordGroupAll);
        handlerService.updateCountGroupByIdIncrement(wordGroupAllDto.getHandlersId());

        return mapperService.toDto(wordGroupAll);
    }

    @Transactional
    public WordGroupAllDto addWordGroupAllNew(WordGroupAllDto wordGroupAllDto) {
        if (wordGroupAllDto.getId() != null) {
            throw new InvalidRequestException("ID must be null for new entity");
        }
        if (wordGroupAllDto.getIdGroup() != null) {
            throw new InvalidRequestException("idGroup must be null for new entity");
        }
        if ((wordGroupAllDto.getFindGroup() == null || wordGroupAllDto.getFindGroup().equals("")) &&
                (wordGroupAllDto.getHashGroup() == null || wordGroupAllDto.getHashGroup().equals(""))) {
            throw new InvalidRequestException("FindGroup or HashGroup must be null for new entity");
        }
        Long handlersId = handlerService.findIdByMinCountGroupParseGroup();
        WordGroupAll wordGroupAll = mapperService.toNewEntity(wordGroupAllDto);
        wordGroupAll.setHandlersId(handlersId);
        wordGroupAllPort.persist(wordGroupAll);
        return mapperService.toDto(wordGroupAll);
    }

    @Transactional
    public WordGroupAllDto updateWordGroupAll(Long id, WordGroupAllDto wordGroupAllDto) {
        if (!Objects.equals(id, wordGroupAllDto.getId())) {
            throw new InvalidRequestException("Id mismatch");
        }
        WordGroupAll wordGroupAll = wordGroupAllPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WordGroupAll not exists id: " + id));
        long oldHandlersId = wordGroupAll.getHandlersId();
        long newHandlersId = wordGroupAllDto.getHandlersId();
        mapperService.updateEntity(wordGroupAll, wordGroupAllDto);

        recalculateHandlerCountGroup(oldHandlersId, newHandlersId);
        return mapperService.toDto(wordGroupAll);
    }

    @Transactional
    public void updateWGAHandlersIdAndTotalSRAndTotalDP(Long id, WordGroupAllDto wordGroupAllDto) {
        if (!Objects.equals(id, wordGroupAllDto.getId())) {
            throw new InvalidRequestException("Id mismatch");
        }
        WordGroupAll wordGroupAll = wordGroupAllPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WordGroupAll not exists id: " + id));
        long oldHandlersId = wordGroupAll.getHandlersId();
        long newHandlersId = wordGroupAllDto.getHandlersId();
        wordGroupAll.setHandlersId(wordGroupAllDto.getHandlersId());
        wordGroupAll.setTotalDetectPrivate(wordGroupAllDto.getTotalDetectPrivate());
        wordGroupAll.setTotalSendRequest(wordGroupAllDto.getTotalSendRequest());
        recalculateHandlerCountGroup(oldHandlersId, newHandlersId);
    }

    @Transactional
    public boolean updateWGALastHandle(Long id, Instant lastHandle) {
        if (lastHandle == null) {
            throw new InvalidRequestException("LastHandle not must be is null");
        }
        return wordGroupAllPort.updateLastHandle(lastHandle, id) > 0;
    }

    @Transactional
    public void deleteById(Long id) {
        wordGroupAllPort.deleteById(id);
    }

    private void recalculateHandlerCountGroup(Long oldHandler, Long newHandler) {
        if (newHandler == -1) {
            handlerService.updateCountGroupByIdDecrement(oldHandler);
        } else if (!Objects.equals(newHandler, oldHandler)) {
            handlerService.updateCountGroupByIdDecrement(oldHandler);
            handlerService.updateCountGroupByIdIncrement(newHandler);
        }
    }

}
