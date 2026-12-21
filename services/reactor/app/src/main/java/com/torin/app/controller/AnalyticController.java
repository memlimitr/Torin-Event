package com.torin.app.controller;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.torin.analytic.service.AnalyticService;
import com.torin.app.common.exception.InvalidDateRangeException;
import com.torin.app.common.exception.NotFoundException;
import com.torin.app.common.swagger.BadRequestResponse;
import com.torin.app.common.swagger.NotFoundResponse;
import com.torin.core.dto.ActivityLeadersDto;
import com.torin.core.dto.AudienceQualityDto;
import com.torin.core.dto.BaseAnanlyticUserDto;
import com.torin.core.dto.BaseMetricsDto;
import com.torin.core.dto.EngagementFunnelDto;
import com.torin.core.dto.UserChangedDto;
import com.torin.core.dto.WordGroupAllChangedDto;
import com.torin.postgres.service.UserChangedService;
import com.torin.postgres.service.WordGroupAllChangedService;
import com.torin.redis.service.CacheService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics", description = "Endpoints for retrieving analytics and statistics")
public class AnalyticController {
        @Autowired
        private WordGroupAllChangedService wordGroupAllChangedService;
        @Autowired
        private UserChangedService userChangedService;
        @Autowired
        private AnalyticService analyticService;

        @Autowired
        private CacheService cacheService;

        @Operation(summary = "Get base metrics", description = "Returns base metrics data for group on date range")
        @ApiResponse(responseCode = "200", description = "Metrics retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/base-metrics")
        public Mono<BaseMetricsDto> getBaseMetrics(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam("id_group") Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:base-metrics:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, BaseMetricsDto.class, Duration.ofDays(1),
                                () -> analyticService.getBaseMetricsAnalytic(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        @Operation(summary = "Get engagement funnel metrics", description = "Returns engagement funnel metrics data for group on date range")
        @ApiResponse(responseCode = "200", description = "Metrics retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/engagement-funnel")
        public Mono<EngagementFunnelDto> getEngagementFunnel(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam("id_group") Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:engagement-funnel:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, EngagementFunnelDto.class, Duration.ofDays(1),
                                () -> analyticService.getEngagementFunnelAnalytic(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        @Operation(summary = "Get audience quality metrics", description = "Returns audience quality metrics data for group on date range")
        @ApiResponse(responseCode = "200", description = "Metrics retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/audience-quality")
        public Mono<AudienceQualityDto> getAudienceQuality(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam("id_group") Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:audience-quality:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, AudienceQualityDto.class, Duration.ofDays(1),
                                () -> analyticService.getAudienceQuality(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        @Operation(summary = "Get activity leaders metrics", description = "Returns activity leaders metrics data for group on date range")
        @ApiResponse(responseCode = "200", description = "Metrics retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/activity-leaders")
        public Mono<ActivityLeadersDto> getActivityLeaders(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam("id_group") Long idGroup) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:activity-leaders:%d:%s:%s".formatted(idGroup, from, to);
                return cacheService.getOrCompute(key, ActivityLeadersDto.class, Duration.ofDays(1),
                                () -> analyticService.getActivityLeaders(idGroup, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("Group not found: " + idGroup)));
        }

        @Operation(summary = "Get base analytic user", description = "Returns base analytic user data on date range")
        @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/base-analytic-user")
        public Mono<BaseAnanlyticUserDto> getBaseAnalyticUser(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "User ID", example = "12345678") @RequestParam(name = "id_user", required = true) Long idUser) {
                if (!from.isBefore(to)) {
                        return Mono.error(new InvalidDateRangeException("Start date must be before end date"));
                }
                String key = "reactor:base-analytic-user:%d:%s:%s".formatted(idUser, from, to);
                return cacheService.getOrCompute(key, BaseAnanlyticUserDto.class, Duration.ofDays(1),
                                () -> analyticService.getBaseAnalyticUser(idUser, from, to))
                                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + idUser)));
        }

        @Operation(summary = "Get user changed", description = "Returns user changed data on date range")
        @ApiResponse(responseCode = "200", description = "Changed retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/user-changed")
        public Flux<UserChangedDto> getUserChanged(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam(name = "from", required = false) Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam(name = "to", required = false) Instant to,
                        @Parameter(description = "User ID", example = "12345678") @RequestParam(name = "id_user", required = true) Long idUser) {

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

        @Operation(summary = "Get group changed", description = "Returns group changed data on date range")
        @ApiResponse(responseCode = "200", description = "Changed retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/word-group-all-changed")
        public Flux<WordGroupAllChangedDto> getWordGroupAllChanged(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam(name = "from", required = false) Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam(name = "to", required = false) Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam(name = "id_group", required = true) Long idGroup) {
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
