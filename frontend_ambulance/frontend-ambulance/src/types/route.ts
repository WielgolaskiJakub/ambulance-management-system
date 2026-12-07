import type { RouteMemberRole, RouteMemberSource } from "./routeMember";

export type RouteStatus = 
  | "CREATED"
  | "IN_PROGRESS"
  | "WAITING"
  | "COMPLETED"

export type RouteTransportOrderReference = {
  id: number;
  orderNumber: string;
  source: string;
  transportOrderStatus: string;
  routeOrderStatus: "PENDING" | "COMPLETED" | "CANCELLED";
  pickupAddress: string | null;
  destinationAddress: string | null;
};

export type RouteResponse = {
  id: number;
  transportOrders: RouteTransportOrderReference[];
  shiftId: number;
  startAddress: string;
  actualDestinationAddress: string;
  distanceKm: number | null;
  startOdometerKm: number | null;
  startedAt: string | null;
  finishedAt: string | null;
  notes: string | null;
  status: string;
  fuelConsumptionNormUsed: number | null;
  estimatedFuelConsumedLiters: number | null;
};

export type RecoveryOrderResultRequest = 
  | {
    transportOrderId: number;
    action: "COMPLETE" | "WAITING_FOR_PICKUP";
  }
  | {
    transportOrderId: number;
    action: "CANCEL";
    cancelReason: string;
    cancelDescription?: string;
  };

  export type FinishRouteAfterOutageRequest = {
    finishedAt: string;
    finishOdometerKm: number;
    orderResults: RecoveryOrderResultRequest[];
  };

  export type RecoveryRouteSummaryResponse = {
    routeId: number;
    registrationPlates: string;
    driverFullName: string;
    startedAt: string;
  };

  export type PaperTransportOrderRequest = {
    paperOrderNumber: string;
    orderType: string;
    source: string;
    priority: string;
    pickupAddress: string;
    destinationAddress: string;
    description?: string;
  };

  export type HistoricalRouteOrderRequest = 
    Omit<RecoveryOrderResultRequest, "transportOrderId"> & (
      | { transportOrderId: number; paperOrder?: never }
      | { transportOrderId?: never; paperOrder: PaperTransportOrderRequest }
    );

    export type CreateHistoricalRouteRequest = {
      shiftId: number;
      startAddress: string;
      actualDestinationAddress: string;
      startedAt: string;
      finishedAt: string;
      startOdometerKm: number;
      finishOdometerKm: number;
      additionalMembers: {
        userId?: number;
        memberName?: string;
        memberRole: RouteMemberRole;
        memberSource: RouteMemberSource;
      }[];
      orders: HistoricalRouteOrderRequest[];
      submissionId: string;
      }