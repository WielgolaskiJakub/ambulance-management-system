package pl.jakub.ambulancemanagement.recovery.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportCancelReason;

public record HistoricalRouteOrderRequest(

        @Positive
        Long transportOrderId,

        @Valid
        PaperTransportOrderRequest paperOrder,

        @NotNull
        RecoveryOrderAction action,

        TransportCancelReason cancelReason,

        String cancelDescription
) {

    @JsonIgnore
    @AssertTrue(message = "Wybierz istniejące zlecenie albo podaj dane zlecenia papierowego.")
    public boolean isOrderSelectionValid(){
        return (transportOrderId != null) == (paperOrder == null);
    }
}
