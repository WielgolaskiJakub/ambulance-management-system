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
import pl.jakub.ambulancemanagement.auth.security.CurrentUserService;
import pl.jakub.ambulancemanagement.exception.ApiException;
import pl.jakub.ambulancemanagement.exception.ErrorCode;
import pl.jakub.ambulancemanagement.recovery.dto.*;
import pl.jakub.ambulancemanagement.route_members.dto.RouteMemberCreateRequest;
import pl.jakub.ambulancemanagement.route_members.service.RouteMemberService;
import pl.jakub.ambulancemanagement.routes.model.Route;
import pl.jakub.ambulancemanagement.routes.model.RouteStatus;
import pl.jakub.ambulancemanagement.routes.repository.RouteRepository;
import pl.jakub.ambulancemanagement.routes.service.RouteService;
import pl.jakub.ambulancemanagement.shifts.model.Shift;
import pl.jakub.ambulancemanagement.shifts.model.ShiftStatus;
import pl.jakub.ambulancemanagement.shifts.repository.ShiftRepository;
import pl.jakub.ambulancemanagement.shifts.service.ShiftService;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportOrder;
import pl.jakub.ambulancemanagement.transport_orders.service.TransportOrderService;
import pl.jakub.ambulancemanagement.users.dto.CrewMemberOptionResponse;
import pl.jakub.ambulancemanagement.users.model.User;
import pl.jakub.ambulancemanagement.users.model.UserRole;
import pl.jakub.ambulancemanagement.users.repository.UserRepository;


import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RecoveryService {

    private final AmbulanceService ambulanceService;
    private final AuditService auditService;
    private final RouteRepository routeRepository;
    private final ShiftService shiftService;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final RouteService routeService;
    private final TransportOrderService transportOrderService;
    private final CurrentUserService currentUserService;
    private final RouteMemberService routeMemberService;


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
        return routeRepository.findByStatusInOrderByStartedAtDesc(List.of(RouteStatus.IN_PROGRESS, RouteStatus.WAITING))
                .stream()
                .map(RecoveryRouteSummaryResponse::fromEntity)
                .toList();
    }

    @Transactional
    public void createHistoricalRoute(CreateHistoricalRouteRequest request){
        Shift shift = shiftService.getShiftById(request.shiftId());
        validateHistoricalRoute(request, shift);

        Route route = routeService.buildHistoricalRoute(shift, request);
        Route savedRoute = routeRepository.save(route);
        routeService.addHistoricalRouteDriver(savedRoute);

        for(RouteMemberCreateRequest member: request.additionalMembers()){
            routeMemberService.addHistoricalRouteMember(savedRoute, member);
        }

        int position =1;

        User createdBy = currentUserService.getCurrentUser();

        for(HistoricalRouteOrderRequest orderRequest: request.orders()){

            TransportOrder order;
            if(orderRequest.transportOrderId() != null){
                order = transportOrderService.getTransportOrderById(orderRequest.transportOrderId());
            } else {
                order = transportOrderService.createPaperTransportOrder(orderRequest.paperOrder(), createdBy);
            }

            routeService.addHistoricalRouteOrder(savedRoute, order, orderRequest, position);
            position++;
        }
        auditService.record(
                AuditAction.HISTORICAL_ROUTE_CREATED,
                AuditEntityType.ROUTE,
                savedRoute.getId(),
                Map.of(
                        "shiftId", shift.getId(),
                        "registrationPlates", shift.getAmbulance().getRegistrationPlates(),
                        "startedAt", request.startedAt().toString(),
                        "finishedAt", request.finishedAt().toString(),
                        "startOdometerKm", request.startOdometerKm(),
                        "finishOdometerKm", request.finishOdometerKm(),
                        "orderCount", request.orders().size()
                ),
                null
        );
    }


    private void validateHistoricalRoute(CreateHistoricalRouteRequest request, Shift shift){
        if(request.finishedAt().isBefore(request.startedAt())){
            throw new ApiException(ErrorCode.INVALID_DATE_TIME);
        }

        if(request.startedAt().isBefore(shift.getStartTime())
        || !request.startedAt().isBefore(shift.getEndTime())){
            throw new ApiException(ErrorCode.INVALID_DATE_TIME);
        }

        if(request.finishOdometerKm() < request.startOdometerKm()){
            throw new ApiException(ErrorCode.INVALID_FINISH_ODOMETER);
        }

        validateUniqueExistingOrders(request.orders());
    }

    private void validateUniqueExistingOrders(List<HistoricalRouteOrderRequest> orders){
        Set<Long> seenOrderIds = new HashSet<>();

        for(HistoricalRouteOrderRequest order: orders){
            Long orderId = order.transportOrderId();

            if(orderId != null && !seenOrderIds.add(orderId)){
                throw new ApiException(ErrorCode.DUPLICATE_ROUTE_ORDER);
            }
        }
    }
}

