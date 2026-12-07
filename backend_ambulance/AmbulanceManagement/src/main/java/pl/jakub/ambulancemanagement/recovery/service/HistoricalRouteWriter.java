package pl.jakub.ambulancemanagement.recovery.service;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.jakub.ambulancemanagement.audit.model.AuditAction;
import pl.jakub.ambulancemanagement.audit.model.AuditEntityType;
import pl.jakub.ambulancemanagement.audit.service.AuditService;
import pl.jakub.ambulancemanagement.auth.security.CurrentUserService;
import pl.jakub.ambulancemanagement.exception.ApiException;
import pl.jakub.ambulancemanagement.exception.ErrorCode;
import pl.jakub.ambulancemanagement.recovery.dto.CreateHistoricalRouteRequest;
import pl.jakub.ambulancemanagement.recovery.dto.HistoricalRouteOrderRequest;
import pl.jakub.ambulancemanagement.route_members.dto.RouteMemberCreateRequest;
import pl.jakub.ambulancemanagement.route_members.service.RouteMemberService;
import pl.jakub.ambulancemanagement.routes.model.Route;
import pl.jakub.ambulancemanagement.routes.repository.RouteRepository;
import pl.jakub.ambulancemanagement.routes.service.RouteService;
import pl.jakub.ambulancemanagement.shifts.model.Shift;
import pl.jakub.ambulancemanagement.shifts.service.ShiftService;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportOrder;
import pl.jakub.ambulancemanagement.transport_orders.service.TransportOrderService;
import pl.jakub.ambulancemanagement.users.model.User;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class HistoricalRouteWriter {

    private final ShiftService shiftService;
    private final RouteService routeService;
    private final RouteMemberService routeMemberService;
    private final CurrentUserService currentUserService;
    private final RouteRepository routeRepository;
    private final TransportOrderService transportOrderService;
    private final AuditService auditService;



    @Transactional
    public void writeHistoricalRoute(CreateHistoricalRouteRequest request, String requestHash) {

        Shift shift = shiftService.getShiftById(request.shiftId());
        validateHistoricalRoute(request, shift);

        Route route = routeService.buildHistoricalRoute(shift, request);
        route.setSubmissionRequestHash(requestHash);
        Route savedRoute = routeRepository.save(route);
        routeService.addHistoricalRouteDriver(savedRoute);

        for (RouteMemberCreateRequest member : request.additionalMembers()) {
            routeMemberService.addHistoricalRouteMember(savedRoute, member);
        }

        int position = 1;

        User createdBy = currentUserService.getCurrentUser();

        for (HistoricalRouteOrderRequest orderRequest : request.orders()) {

            TransportOrder order;
            if (orderRequest.transportOrderId() != null) {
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


    private void validateHistoricalRoute(CreateHistoricalRouteRequest request, Shift shift) {
        if (request.finishedAt().isBefore(request.startedAt())) {
            throw new ApiException(ErrorCode.INVALID_DATE_TIME);
        }

        if (request.startedAt().isBefore(shift.getStartTime())
                || !request.startedAt().isBefore(shift.getEndTime())) {
            throw new ApiException(ErrorCode.INVALID_DATE_TIME);
        }

        if (request.finishOdometerKm() < request.startOdometerKm()) {
            throw new ApiException(ErrorCode.INVALID_FINISH_ODOMETER);
        }

        validateUniqueExistingOrders(request.orders());
    }

    private void validateUniqueExistingOrders(List<HistoricalRouteOrderRequest> orders) {
        Set<Long> seenOrderIds = new HashSet<>();

        for (HistoricalRouteOrderRequest order : orders) {
            Long orderId = order.transportOrderId();

            if (orderId != null && !seenOrderIds.add(orderId)) {
                throw new ApiException(ErrorCode.DUPLICATE_ROUTE_ORDER);
            }
        }
    }
}
