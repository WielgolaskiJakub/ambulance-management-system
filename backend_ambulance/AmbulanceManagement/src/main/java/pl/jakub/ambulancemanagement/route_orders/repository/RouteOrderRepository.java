package pl.jakub.ambulancemanagement.route_orders.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.jakub.ambulancemanagement.route_orders.model.RouteOrder;
import pl.jakub.ambulancemanagement.route_orders.model.RouteOrderStatus;
import pl.jakub.ambulancemanagement.routes.model.RouteStatus;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportOrder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RouteOrderRepository extends JpaRepository<RouteOrder, Long> {
    List<RouteOrder> findByRoute_IdOrderByPositionAsc(Long routeId);

    List<RouteOrder> findByTransportOrder_Id(Long transportOrderId);

    Boolean existsByTransportOrder_IdAndRoute_StatusIn(Long transportOrderId, List<RouteStatus> statuses);

    List<RouteOrder> findByRoute_Shift_Driver_Id(Long driverId);

    @Query("""
                select distinct ro.transportOrder
                from RouteOrder ro
                join RouteMember rm on rm.route.id = ro.route.id
                where rm.user.id = :userId
            """)
    List<TransportOrder> findTransportOrdersByRouteMemberUserId(@Param("userId") Long userId);

    @Query("""
            select distinct ro.transportOrder
            from RouteOrder ro
            where ro.route.shift.driver.id = :driverId
            """)
    List<TransportOrder> findTransportOrdersByRouteDriverId(@Param("driverId") Long driverId);

    List<RouteOrder> findByRoute_IdAndStatusOrderByPositionAsc(
            Long routeId,
            RouteOrderStatus status
    );

    Optional<RouteOrder> findByRoute_IdAndTransportOrder_Id(
            Long routeId,
            Long transportOrderId
    );

    interface OrderRouteStart {
        Long getOrderId();
        LocalDateTime getStartedAt();
    }

    @Query("""
        select ro.transportOrder.id as orderId,
               min(ro.route.startedAt) as startedAt
        from RouteOrder ro
        where ro.transportOrder.id in :orderIds
          and ro.route.startedAt is not null
        group by ro.transportOrder.id
        """)
    List<OrderRouteStart> findFirstRouteStarts(@Param("orderIds") List<Long> orderIds);
}
