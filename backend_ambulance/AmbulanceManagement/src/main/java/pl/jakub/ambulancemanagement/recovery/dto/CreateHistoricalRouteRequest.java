package pl.jakub.ambulancemanagement.recovery.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import pl.jakub.ambulancemanagement.route_members.dto.RouteMemberCreateRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record CreateHistoricalRouteRequest(

        @NotNull
        @Positive
        Long shiftId,

        @NotBlank
        @Size(max = 255)
        String startAddress,

        @NotBlank
        @Size(max = 255)
        String actualDestinationAddress,

        @NotNull
        LocalDateTime startedAt,

        @NotNull
        LocalDateTime finishedAt,

        @NotNull
        @PositiveOrZero
        Integer startOdometerKm,

        @NotNull
        @PositiveOrZero
        Integer finishOdometerKm,

        @NotNull
        List<@NotNull @Valid RouteMemberCreateRequest> additionalMembers,

        @NotEmpty
        List<@NotNull @Valid HistoricalRouteOrderRequest> orders,

        @NotNull
        UUID submissionId
) {
}
