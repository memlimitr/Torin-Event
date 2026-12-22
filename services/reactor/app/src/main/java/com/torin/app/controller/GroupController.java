package com.torin.app.controller;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.torin.app.common.swagger.BadRequestResponse;
import com.torin.app.common.swagger.NotFoundResponse;
import com.torin.app.service.GroupService;
import com.torin.core.dto.ChatDto;
import com.torin.core.dto.ParticipantChangedDto;
import com.torin.core.dto.WordGroupAllDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/group")
@Tag(name = "Group", description = "Endpoints for data of groups")
public class GroupController {

        @Autowired
        private GroupService groupService;

        @Operation(summary = "Get group", description = "Returns group by id or username")
        @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping
        public Flux<WordGroupAllDto> getGroupByIdGroupOrUsername(
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam(name = "id_group", required = false) Long idGroup,
                        @Parameter(description = "Username", example = "cumshot") @RequestParam(name = "username", required = false) String username) {

                return groupService.getGroupByIdGroupOrUsername(idGroup, username);
        }

        @Operation(summary = "Get chats", description = "Returns chats by id of group or id of user")
        @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("get-chats")
        public Flux<ChatDto> getChats(
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam(name = "id_group", required = false) Long idGroup,
                        @Parameter(description = "User ID", example = "12345678") @RequestParam(name = "id_user", required = false) Long idUser) {
                return groupService.getChats(idGroup, idUser);
        }

        @Operation(summary = "Get participant changed", description = "Returns participant changed by id of group on date range")
        @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("get-participant-changed")
        public Flux<ParticipantChangedDto> getParticipantChanged(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam("id_group") Long idGroup) {
                return groupService.getParticipantChanged(from, to, idGroup);
        }

        @Operation(summary = "Add new group for handle", description = "Add group and returns new group with purpose handler")
        @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @PostMapping
        public Mono<WordGroupAllDto> addNewGroup(
                        @Parameter(description = "Username", example = "cumshot")@RequestParam(name = "username", required = false) String username,
                        @Parameter(description = "Hash", example = "2H65F7Cc7380kght")@RequestParam(name = "hash", required = false) String hash) {
                return groupService.addWordGroupAll(username, hash);
        }
}
