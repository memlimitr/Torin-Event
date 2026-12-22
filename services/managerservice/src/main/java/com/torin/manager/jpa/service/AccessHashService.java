package com.torin.manager.jpa.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.torin.manager.common.exception.ResourceNotFoundException;
import com.torin.manager.dto.AccessHashDto;
import com.torin.manager.jpa.port.AccessHashPort;

@Service
public class AccessHashService {
    private final AccessHashPort accessHashPort;

    public AccessHashService(AccessHashPort accessHashPort) {
        this.accessHashPort = accessHashPort;
    }

    @Transactional 
    public int insertOrUpdate(AccessHashDto accessHashDto) {
        return accessHashPort.insertDoUpdate(accessHashDto.idUser(), accessHashDto.idGroup(), accessHashDto.hash());
    }

    @Transactional
    public int deleteByIdGroup(Long idUser, Long idGroup) {
        return accessHashPort.deleteByIdUserAndIdGroup(idUser, idGroup);
    }

    @Transactional(readOnly = true)
    public AccessHashDto findHashByIdGroup(Long idUser, Long idGroup) {
        return accessHashPort.findByIdUserAndIdGroup(idUser, idGroup).orElseThrow(() -> new ResourceNotFoundException("Access hash not found"));
    }
}
