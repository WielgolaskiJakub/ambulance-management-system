package pl.jakub.ambulancemanagement.recovery.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.jakub.ambulancemanagement.ambulances.dto.AmbulanceResponse;
import pl.jakub.ambulancemanagement.ambulances.model.Ambulance;
import pl.jakub.ambulancemanagement.ambulances.service.AmbulanceService;
import pl.jakub.ambulancemanagement.audit.model.AuditAction;
import pl.jakub.ambulancemanagement.audit.model.AuditEntityType;
import pl.jakub.ambulancemanagement.audit.service.AuditService;
import pl.jakub.ambulancemanagement.exception.ApiException;
import pl.jakub.ambulancemanagement.exception.ErrorCode;
import pl.jakub.ambulancemanagement.recovery.dto.RecoverActiveShiftRequest;
import pl.jakub.ambulancemanagement.recovery.dto.RecoveryRouteSummaryResponse;
import pl.jakub.ambulancemanagement.recovery.dto.RecoveryShiftSummaryResponse;
import pl.jakub.ambulancemanagement.recovery.dto.RestoreAmbulanceStateRequest;
import pl.jakub.ambulancemanagement.routes.model.RouteStatus;
import pl.jakub.ambulancemanagement.routes.repository.RouteRepository;
import pl.jakub.ambulancemanagement.shifts.model.Shift;
import pl.jakub.ambulancemanagement.shifts.model.ShiftStatus;
import pl.jakub.ambulancemanagement.shifts.repository.ShiftRepository;
import pl.jakub.ambulancemanagement.shifts.service.ShiftService;
import pl.jakub.ambulancemanagement.users.dto.CrewMemberOptionResponse;
import pl.jakub.ambulancemanagement.users.model.UserRole;
import pl.jakub.ambulancemanagement.users.repository.UserRepository;


import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RecoveryService {

    private final AmbulanceService ambulanceService;
    private final AuditService auditService;
    private final RouteRepository routeRepository;
    private final ShiftService shiftService;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<AmbulanceResponse> getAmbulancesForRecovery(){
        return ambulanceService.getAllAmbulances()
                .stream()
                .map(AmbulanceResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<RecoveryShiftSummaryResponse> getActiveShiftForAmbulance(Long ambulanceId){
        ambulanceService.getAmbulanceById(ambulanceId);

        return shiftRepository.findByAmbulance_IdAndStatus(ambulanceId, ShiftStatus.ACTIVE)
                .map(RecoveryShiftSummaryResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<CrewMemberOptionResponse> getDriversForRecovery(){
        return userRepository.findByActiveTrueAndUserRoleOrderByLastNameAscFirstNameAsc(UserRole.DRIVER)
                .stream()
                .map(CrewMemberOptionResponse::fromEntity)
                .toList();
    }

    @Transactional
    public void restoreAmbulanceState(RestoreAmbulanceStateRequest request, Long id) {

        Ambulance ambulance = ambulanceService.getAmbulanceById(id);

        if (request.estimatedFuelLiters().compareTo(ambulance.getTankCapacityLiters()) > 0) {
            throw new ApiException(ErrorCode.INVALID_RECOVERY_ESTIMATED_FUEL_REQUEST);
        }
        if (request.mileage() < ambulance.getMileage()) {
            throw new ApiException(ErrorCode.INVALID_RECOVERY_MILEAGE_REQUEST);
        }

        Map<String, Object> details = new HashMap<>();
        details.put("registrationPlates", ambulance.getRegistrationPlates());
        details.put("previousMileage", ambulance.getMileage());
        details.put("newMileage", request.mileage());
        details.put("previousEstimatedFuelLiters", ambulance.getEstimatedFuelLiters());
        details.put("newEstimatedFuelLiters", request.estimatedFuelLiters());

        ambulance.setMileage(request.mileage());
        ambulance.setEstimatedFuelLiters(request.estimatedFuelLiters());
        ambulance.setFuelEstimateUpdatedAt(LocalDateTime.now());

        auditService.record(
                AuditAction.AMBULANCE_STATE_RESTORED,
                AuditEntityType.AMBULANCE,
                ambulance.getId(),
                details,
                request.reason().trim()
        );
    }

    @Transactional
    public void finishShiftAfterOutage(Long shiftId) {

        Shift shift = shiftService.finishShiftAfterOutage(shiftId);

        Map<String, Object> details = new HashMap<>();
        details.put("registrationPlates", shift.getAmbulance().getRegistrationPlates());
        details.put("driverId", shift.getDriver().getId());
        details.put("driverFullName", shift.getDriver().getFirstName() + " " + shift.getDriver().getLastName());
        details.put("startTime", shift.getStartTime().toString());
        details.put("endTime", shift.getEndTime().toString());

        auditService.record(
                AuditAction.SHIFT_FINISHED_AFTER_OUTAGE,
                AuditEntityType.SHIFT,
                shift.getId(),
                details,
                null
        );
    }

    @Transactional
    public void recoverActiveShift(RecoverActiveShiftRequest request){
        Shift shift = shiftService.openShiftAfterOutage(request);

        Map<String, Object> details = new HashMap<>();
        details.put("registrationPlates", shift.getAmbulance().getRegistrationPlates());
        details.put("driverId", shift.getDriver().getId());
        details.put("driverFullName", shift.getDriver().getFirstName() + " " + shift.getDriver().getLastName());
        details.put("shiftType", shift.getShiftType().name());
        details.put("startTime", shift.getStartTime().toString());
        details.put("endTime", shift.getEndTime().toString());

        auditService.record(
                AuditAction.SHIFT_RECOVERED,
                AuditEntityType.SHIFT,
                shift.getId(),
                details,
                null
        );
    }

    @Transactional
    public List<RecoveryRouteSummaryResponse> getRoutesForRecovery(){
        return routeRepository.findByStatusOrderByStartedAtDesc(RouteStatus.IN_PROGRESS)
                .stream()
                .map(RecoveryRouteSummaryResponse::fromEntity)
                .toList();
    }
}