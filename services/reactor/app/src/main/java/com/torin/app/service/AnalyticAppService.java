package com.torin.app.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;

import com.torin.postgres.service.UserChangedService;
import com.torin.postgres.service.WordGroupAllChangedService;
import com.torin.redis.service.CacheService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import com.torin.analytic.service.AnalyticService;
import com.torin.app.common.exception.InvalidDateRangeException;
import com.torin.app.common.exception.NotFoundException;
import com.torin.core.dto.ActivityLeadersDto;
import com.torin.core.dto.AudienceQualityDto;
import com.torin.core.dto.BaseAnanlyticUserDto;
import com.torin.core.dto.BaseMetricsDto;
import com.torin.core.dto.EngagementFunnelDto;
import com.torin.core.dto.UserChangedDto;
import com.torin.core.dto.WordGroupAllChangedDto;

@Service
public class AnalyticAppService {
        private final WordGroupAllChangedService wordGroupAllChangedService;
        private final UserChangedService userChangedService;
        private final AnalyticService analyticService;
        private final CacheService cacheService;

        public AnalyticAppService(WordGroupAllChangedService wordGroupAllChangedService,
                        UserChangedService userChangedService, AnalyticService analyticService,
                        CacheService cacheService) {
                this.wordGroupAllChangedService = wordGroupAllChangedService;
                this.userChangedService = userChangedService;
                this.analyticService = analyticService;
                this.cacheService = cacheService;
        }

        public Mono<BaseMetricsDto> getBaseMetrics(Instant from, Instant to, Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:base-metrics:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, BaseMetricsDto.class, Duration.ofDays(1),
                                () -> analyticService.getBaseMetricsAnalytic(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        public Mono<EngagementFunnelDto> getEngagementFunnel(Instant from, Instant to, Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:engagement-funnel:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, EngagementFunnelDto.class, Duration.ofDays(1),
                                () -> analyticService.getEngagementFunnelAnalytic(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        public Mono<AudienceQualityDto> getAudienceQuality(Instant from, Instant to, Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:audience-quality:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, AudienceQualityDto.class, Duration.ofDays(1),
                                () -> analyticService.getAudienceQuality(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        public Mono<ActivityLeadersDto> getActivityLeaders(Instant from, Instant to, Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:activity-leaders:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, ActivityLeadersDto.class, Duration.ofDays(1),
                                () -> analyticService.getActivityLeaders(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        public Mono<BaseAnanlyticUserDto> getBaseAnalyticUser(Instant from, Instant to, Long idUser) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:base-analytic-user:%d:%s:%s".formatted(idUser, from, to);
                return cacheService.getOrCompute(key, BaseAnanlyticUserDto.class, Duration.ofDays(1),
                                () -> analyticService.getBaseAnalyticUser(idUser, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + idUser)));
        }

        public Flux<UserChangedDto> getUserChanged(Instant from, Instant to, Long idUser) {
                if (from == null || to == null) {
                        String key = "reactor:user-changed-all:%d".formatted(idUser);
                        return cacheService.getOrComputeFlux(key, UserChangedDto.class, Duration.ofHours(12),
                                        () -> userChangedService.findAll(idUser))
                                        .switchIfEmpty(Flux
                                                        .error(new NotFoundException("Changed not found: " + idUser)));
                } else {
                        if (!from.isBefore(to)) {
                                return Flux.error(new InvalidDateRangeException("Start date must be before end date"));
                        }
                        String key = "reactor:user-changed:%d:%s:%s".formatted(idUser, from, to);
                        return cacheService.getOrComputeFlux(key, UserChangedDto.class, Duration.ofHours(12),
                                        () -> userChangedService.findAllBetweenUpdatedAt(idUser, from, to))
                                        .switchIfEmpty(Flux
                                                        .error(new NotFoundException("Changed not found: " + idUser)));
                }
        }

        public Flux<WordGroupAllChangedDto> getWordGroupAllChanged(Instant from, Instant to, Long idGroup) {
                if (from == null || to == null) {
                        String key = "reactor:group-changed-all:%d".formatted(idGroup);
                        return cacheService.getOrComputeFlux(key, WordGroupAllChangedDto.class, Duration.ofHours(12),
                                        () -> wordGroupAllChangedService.findAll(idGroup)).switchIfEmpty(
                                                        Flux
                                                                        .error(new NotFoundException(
                                                                                        "Changed not found: "
                                                                                                        + idGroup)));
                } else {
                        if (!from.isBefore(to)) {
                                return Flux.error(new InvalidDateRangeException("Start date must be before end date"));
                        }
                        String key = "reactor:group-changed:%d:%s:%s".formatted(idGroup, from, to);
                        return cacheService.getOrComputeFlux(key, WordGroupAllChangedDto.class, Duration.ofHours(12),
                                        () -> wordGroupAllChangedService.findAllBetweenDate(idGroup, from, to))
                                        .switchIfEmpty(Flux
                                                        .error(new NotFoundException("Changed not found: " + idGroup)));
                }
        }
}
