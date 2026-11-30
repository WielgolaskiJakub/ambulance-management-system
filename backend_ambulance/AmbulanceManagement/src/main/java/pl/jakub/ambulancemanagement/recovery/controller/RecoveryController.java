package pl.jakub.ambulancemanagement.recovery.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pl.jakub.ambulancemanagement.ambulances.dto.AmbulanceResponse;
import pl.jakub.ambulancemanagement.recovery.dto.*;
import pl.jakub.ambulancemanagement.recovery.service.RecoveryAccessService;
import pl.jakub.ambulancemanagement.recovery.service.RecoveryService;
import pl.jakub.ambulancemanagement.routes.dto.RouteResponse;
import pl.jakub.ambulancemanagement.routes.service.RouteService;
import pl.jakub.ambulancemanagement.users.dto.CrewMemberOptionResponse;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/recovery")
public class RecoveryController {

    private final RecoveryService recoveryService;
    private final RouteService routeService;
    private final RecoveryAccessService recoveryAccessService;

    @GetMapping("/access")
    @PreAuthorize("isAuthenticated()")
    public boolean hasRecoveryAccess() {
        return recoveryAccessService.canRestoreOperations();
    }

    @GetMapping("/ambulances")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    public List<AmbulanceResponse> getAmbulancesForRecovery(){
        return recoveryService.getAmbulancesForRecovery();
    }
    @GetMapping("/routes")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    public List<RecoveryRouteSummaryResponse> getRoutesForRecovery() {
        return recoveryService.getRoutesForRecovery();
    }

    @GetMapping("/routes/{routeId}")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    public RouteResponse getRouteForRecovery(@PathVariable Long routeId) {
        return RouteResponse.fromEntity(routeService.getRouteById(routeId));
    }

    @GetMapping("/ambulances/{ambulanceId}/active-shift")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    public ResponseEntity<RecoveryShiftSummaryResponse> getActiveShiftForAmbulance(
            @PathVariable Long ambulanceId
    ){
    return recoveryService.getActiveShiftForAmbulance(ambulanceId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/drivers")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    public List<CrewMemberOptionResponse> getDriverForRecovery(){
        return recoveryService.getDriversForRecovery();
    }

    @PostMapping("/routes/{routeId}/finish")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finishRouteAfterOutage(
            @PathVariable Long routeId,
            @Valid @RequestBody FinishRouteAfterOutageRequest request){
        routeService.finishRouteAfterOutage(routeId, request);
    }

    @PostMapping("/shifts/{shiftId}/finish")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finishShiftAfterOutage(
            @PathVariable Long shiftId){
        recoveryService.finishShiftAfterOutage(shiftId);
    }

    @PostMapping("/shifts/open")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    @ResponseStatus(HttpStatus.CREATED)
    public void openShiftAfterOutage(
            @Valid @RequestBody RecoverActiveShiftRequest request
            ) {
        recoveryService.recoverActiveShift(request);
    }

    @PostMapping("/routes")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public void createHistoricalRoute(
            @Valid @RequestBody CreateHistoricalRouteRequest request
    ){
        recoveryService.createHistoricalRoute(request);
    }

    @PatchMapping("/ambulances/{id}/state")
    @PreAuthorize("@recoveryAccessService.canRestoreOperations()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restoreAmbulanceState(
            @PathVariable Long id,
            @Valid @RequestBody RestoreAmbulanceStateRequest request) {
        recoveryService.restoreAmbulanceState(request, id);
    }

}
