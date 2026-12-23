package com.torin.app.service;

import java.time.Duration;

import org.springframework.stereotype.Service;

import com.torin.analytic.service.AnalyticService;
import com.torin.app.common.exception.InvalidRequestException;
import com.torin.app.common.exception.NotFoundException;
import com.torin.core.dto.UserDto;
import com.torin.core.dto.WordGroupAllDto;
import com.torin.es.service.ElasticsearchService;
import com.torin.redis.service.CacheService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class UserService {
    private final AnalyticService analyticService;
    private final ElasticsearchService esService;
    private final CacheService cacheService;

    public UserService(AnalyticService analyticService, ElasticsearchService elasticsearchService,
            CacheService cacheService) {
        this.analyticService = analyticService;
        this.esService = elasticsearchService;
        this.cacheService = cacheService;
    }

    public Flux<WordGroupAllDto> getGroupsOfUserByIdGroupOrUsername(Long idUser, String username) {
        boolean hasId = idUser != null;
        boolean hasUsername = username != null && !username.isBlank();
        if (!hasId && !hasUsername) {
            return Flux.error(new InvalidRequestException("Either id or username must be provided"));
        }
        String key = "reactor:group-of-user:%s:%s".formatted(idUser, username);
        return cacheService.getOrComputeFlux(key, WordGroupAllDto.class, Duration.ofHours(1),
                () -> analyticService.getGroupsOfUser(idUser, username))
                .switchIfEmpty(Flux.error(
                        new NotFoundException("User not found for idUser " + idUser + " or username " + username)));
    }

    public Mono<UserDto> getUserByIdUserOrUsername(Long idUser, String username) {
        boolean hasId = idUser != null;
        boolean hasUsername = username != null && !username.isBlank();
        if (!hasId && !hasUsername) {
            return Mono.error(new InvalidRequestException("Either id or username must be provided"));
        }
        String key = "reactor:user:%s:%s".formatted(idUser, username);
        return cacheService.getOrCompute(key, UserDto.class, Duration.ofHours(1),
                () -> esService.searchUser(idUser, username)).switchIfEmpty(
                        Mono.error(
                                new NotFoundException(
                                        "User not found for idUser " + idUser + " or username " + username)));
    }
}
