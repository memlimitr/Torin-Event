package com.torin.app.controller;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.torin.app.common.swagger.BadRequestResponse;
import com.torin.app.common.swagger.NotFoundResponse;
import com.torin.app.service.AnalyticAppService;
import com.torin.core.dto.ActivityLeadersDto;
import com.torin.core.dto.AudienceQualityDto;
import com.torin.core.dto.BaseAnanlyticUserDto;
import com.torin.core.dto.BaseMetricsDto;
import com.torin.core.dto.EngagementFunnelDto;
import com.torin.core.dto.UserChangedDto;
import com.torin.core.dto.WordGroupAllChangedDto;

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
        private AnalyticAppService analyticAppService;

        @Operation(summary = "Get base metrics", description = "Returns base metrics data for group on date range")
        @ApiResponse(responseCode = "200", description = "Metrics retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/base-metrics")
        public Mono<BaseMetricsDto> getBaseMetrics(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam("id_group") Long idGroup) {
                return analyticAppService.getBaseMetrics(from, to, idGroup);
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
                return analyticAppService.getEngagementFunnel(from, to, idGroup);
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
                return analyticAppService.getAudienceQuality(from, to, idGroup);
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
                return analyticAppService.getActivityLeaders(from, to, idGroup);
        }

        @Operation(summary = "Get base analytic user", description = "Returns base analytic user on date range")
        @ApiResponse(responseCode = "200", description = "Data retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/base-analytic-user")
        public Mono<BaseAnanlyticUserDto> getBaseAnalyticUser(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam("from") Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam("to") Instant to,
                        @Parameter(description = "User ID", example = "12345678") @RequestParam(name = "id_user", required = true) Long idUser) {
                return analyticAppService.getBaseAnalyticUser(from, to, idUser);
        }

        @Operation(summary = "Get user changed", description = "Returns user changed on date range")
        @ApiResponse(responseCode = "200", description = "Changed retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/user-changed")
        public Flux<UserChangedDto> getUserChanged(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam(name = "from", required = false) Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam(name = "to", required = false) Instant to,
                        @Parameter(description = "User ID", example = "12345678") @RequestParam(name = "id_user", required = true) Long idUser) {

                return analyticAppService.getUserChanged(from, to, idUser);
        }

        @Operation(summary = "Get group changed", description = "Returns group changed on date range")
        @ApiResponse(responseCode = "200", description = "Changed retrieved successfully")
        @BadRequestResponse
        @NotFoundResponse
        @GetMapping("/word-group-all-changed")
        public Flux<WordGroupAllChangedDto> getWordGroupAllChanged(
                        @Parameter(description = "Start of the time range", example = "2026-12-01T04:20:00Z") @RequestParam(name = "from", required = false) Instant from,
                        @Parameter(description = "End of the time range", example = "2026-12-10T04:20:00Z") @RequestParam(name = "to", required = false) Instant to,
                        @Parameter(description = "Group ID", example = "12345678") @RequestParam(name = "id_group", required = true) Long idGroup) {
                return analyticAppService.getWordGroupAllChanged(from, to, idGroup);
        }
}
