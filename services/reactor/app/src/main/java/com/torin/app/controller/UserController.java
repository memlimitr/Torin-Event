package com.torin.app.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.torin.app.common.swagger.BadRequestResponse;
import com.torin.app.common.swagger.NotFoundResponse;
import com.torin.app.service.UserService;
import com.torin.core.dto.UserDto;
import com.torin.core.dto.WordGroupAllDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/user")
@Tag(name = "User", description = "Endpoints for data of users")
public class UserController {

    @Autowired
    private UserService userService;

    @Operation(summary = "Get groups of user", description = "Returns groups of user by id or username")
    @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
    @BadRequestResponse
    @NotFoundResponse
    @GetMapping("/groups")
    public Flux<WordGroupAllDto> getGroupsOfUserByIdGroupOrUsername(
            @RequestParam(name = "id_user", required = false) Long idUser,
            @RequestParam(name = "username", required = false) String username) {
        return userService.getGroupsOfUserByIdGroupOrUsername(idUser, username);
    }

    @Operation(summary = "Get user", description = "Returns user by id or username")
    @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
    @BadRequestResponse
    @NotFoundResponse
    @GetMapping
    public Mono<UserDto> getUserByIdUserOrUsername(@RequestParam(name = "id_user", required = false) Long idUser,
            @RequestParam(name = "username", required = false) String username) {
        return userService.getUserByIdUserOrUsername(idUser, username);
    }
}
