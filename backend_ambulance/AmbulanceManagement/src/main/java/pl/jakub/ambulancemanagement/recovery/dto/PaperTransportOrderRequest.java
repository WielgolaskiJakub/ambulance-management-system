package pl.jakub.ambulancemanagement.recovery.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportOrderType;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportPriority;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportSource;

public record PaperTransportOrderRequest(
        @NotBlank
        @Size(max = 100)
        String paperOrderNumber,

        @NotNull
        TransportOrderType orderType,

        @NotNull
        TransportSource source,

        @NotNull
        TransportPriority priority,

        @NotBlank
        String pickupAddress,

        @NotBlank
        String destinationAddress,

        @Size(max = 1000)
        String description

) {
}
