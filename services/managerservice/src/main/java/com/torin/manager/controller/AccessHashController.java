package com.torin.manager.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.torin.manager.dto.AccessHashDto;
import com.torin.manager.jpa.service.AccessHashService;

@RestController
@RequestMapping("api/v1/access-hash")
public class AccessHashController {
    private final AccessHashService accessHashService;

    public AccessHashController(AccessHashService accessHashService) {
        this.accessHashService = accessHashService;
    }

    @PostMapping
    public int addOrUpdate(@RequestBody AccessHashDto accessHashDto) {
        return accessHashService.insertOrUpdate(accessHashDto);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestParam Long idUser, @RequestParam Long idGroup) {
        accessHashService.deleteByIdGroup(idUser, idGroup);
    }

    @GetMapping
    public AccessHashDto getAccessHash(@RequestParam Long idUser, @RequestParam Long idGroup) {
        return accessHashService.findHashByIdGroup(idUser, idGroup);
    }
}
