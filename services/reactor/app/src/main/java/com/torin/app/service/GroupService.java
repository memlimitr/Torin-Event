package com.torin.app.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.torin.app.common.exception.InvalidRequestException;
import com.torin.app.common.exception.NotFoundException;
import com.torin.core.dto.ChatDto;
import com.torin.core.dto.ParticipantChangedDto;
import com.torin.core.dto.WordGroupAllDto;
import com.torin.es.service.ElasticsearchService;
import com.torin.postgres.service.WordGroupAllService;
import com.torin.redis.service.CacheService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class GroupService {
    private final WordGroupAllService wordGroupAllService;
    private final WebClient webClient;
    private final ElasticsearchService esService;
    private final CacheService cacheService;

    public GroupService(@Qualifier("managerWebClient") WebClient webClient, WordGroupAllService wordGroupAllService,
            ElasticsearchService elasticsearchService,
            CacheService cacheService) {
        this.webClient = webClient;
        this.wordGroupAllService = wordGroupAllService;
        this.esService = elasticsearchService;
        this.cacheService = cacheService;
    }

    public Flux<WordGroupAllDto> getGroupByIdGroupOrUsername(Long idGroup, String username) {
        boolean hasId = idGroup != null;
        boolean hasUsername = username != null && !username.isBlank();

        if (!hasId && !hasUsername) {
            return Flux.error(new InvalidRequestException(
                    "Either id or username must be provided (but not both)"));
        }

        String key = "reactor:group:";
        if (hasId) {
            return cacheService.getOrCompute(key + idGroup, WordGroupAllDto.class, Duration.ofHours(1),
                    () -> wordGroupAllService.findByIdGroup(idGroup))
                    .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)))
                    .flux();
        }
        return cacheService.getOrComputeFlux(key + username, WordGroupAllDto.class, Duration.ofHours(1),
                () -> wordGroupAllService.findByFindGroup(username))
                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + username)));
    }

    public Flux<ChatDto> getChats(Long idGroup, Long idUser) {
        boolean hasIdGroup = idGroup != null;
        boolean hasIdUser = idUser != null;

        if (!hasIdGroup && !hasIdUser) {
            return Flux.error(new InvalidRequestException(
                    "Either id or username must be provided (but not both)"));
        }
        String key = "reactor:chats:%s:%s".formatted(idUser, idGroup);
        return cacheService.getOrComputeFlux(key, ChatDto.class, Duration.ofHours(1),
                () -> esService.searchChatStreamUnique(idUser, idGroup)).switchIfEmpty(
                        Flux
                                .error(new NotFoundException(
                                        "Chats not found for idUser: " + idUser + " or idGroup: " + idGroup)));
    }

    public Flux<ParticipantChangedDto> getParticipantChanged(Instant from, Instant to, Long idGroup) {
        String key = "reactor:participant-changed:%d:%s:%s".formatted(idGroup, from, to);
        return cacheService.getOrComputeFlux(key, ParticipantChangedDto.class, Duration.ofHours(1),
                () -> esService.searchParticipantChangedStream(idGroup, from, to)).switchIfEmpty(
                        Flux
                                .error(new NotFoundException("Participant changed for group not found: " + idGroup)));
    }

    public Mono<WordGroupAllDto> addWordGroupAll(String username, String hash) {
        boolean hasUsername = username != null && !username.isBlank();
        boolean hasHash = hash != null && !hash.isBlank();

        if (hasUsername == hasHash) {
            return Mono.error(new InvalidRequestException(
                    "Either username or hash must be provided (but not both)"));
        }
        return webClient.post()
                .uri("api/v1/word-group-all/prehandle-new-chat")
                .bodyValue(new WordGroupAllDto(username, hash))
                .retrieve()
                .onStatus(
                        status -> status.value() == 400,
                        response -> response.createException()
                                .map(ex -> new InvalidRequestException(ex.getMessage())))
                .onStatus(
                        status -> status.value() == 404,
                        response -> response.createException()
                                .map(ex -> new NotFoundException(ex.getMessage())))
                .bodyToMono(WordGroupAllDto.class);
    }
}
