import { axiosClient } from "./axiosClient";
import type {
  FinishRouteAfterOutageRequest,
  RouteResponse,
  RecoveryRouteSummaryResponse,
  CreateHistoricalRouteRequest,
} from "../types/route";
import type { 
  ResotreAmbulanceStateRequest,
  AmbulanceResponse
 } from "../types/ambulance";
 import type {
   RecoverActiveShiftRequest,
  RecoveryShiftSummaryResponse
 } from "../types/shift";



 export type RecoveryDriverOption = {
  id: number;
  firstName: string;
  lastName: string;
 };


export async function finishRouteAfterOutage(
  routeId: number,
  request: FinishRouteAfterOutageRequest
): Promise<void> {
  await axiosClient.post<void>(
    `/api/v1/recovery/routes/${routeId}/finish`,
    request
  );
}

export async function getRouteForRecovery(routeId: number): Promise<RouteResponse> {
  const response = await axiosClient.get<RouteResponse>(
    `/api/v1/recovery/routes/${routeId}`
  );

  return response.data;
}

export async function getRoutesForRecovery(): Promise<RecoveryRouteSummaryResponse[]> {
  const response = await axiosClient.get<RecoveryRouteSummaryResponse[]>(
    "/api/v1/recovery/routes"
  );

  return response.data;
}

export async function getRecoveryAccess(): Promise<boolean> {
  const response = await axiosClient.get<boolean>("/api/v1/recovery/access");
  return response.data;
}

export async function restoreAmbulanceState(
  ambulanceId: number,
  request: ResotreAmbulanceStateRequest
): Promise<void> {
  await axiosClient.patch<void>(`/api/v1/recovery/ambulances/${ambulanceId}/state`,
    request
  );
}

export async function getAmbulancesForRecovery(): Promise<AmbulanceResponse[]> {
  const respone = await axiosClient.get<AmbulanceResponse[]>("/api/v1/recovery/ambulances");

  return respone.data;
}

export async function getActiveShiftForAmbulance(
  ambulanceId: number
): Promise<RecoveryShiftSummaryResponse | null>{
  const response = await axiosClient.get<RecoveryShiftSummaryResponse>(
    `/api/v1/recovery/ambulances/${ambulanceId}/active-shift`
  );

  if(response.status === 204){
    return null;
  }

  return response.data;
}

export async function finishShiftAfterOutage(shiftId:number):Promise<void> {
  await axiosClient.post<void>(`/api/v1/recovery/shifts/${shiftId}/finish`);
}

export async function openShiftAfterOutage(
  request: RecoverActiveShiftRequest
):Promise<void>{
  await axiosClient.post<void>("/api/v1/recovery/shifts/open", request);
}

export async function getDriversForRecovery(): Promise<RecoveryDriverOption[]>{
  const response = await axiosClient.get<RecoveryDriverOption[]>("/api/v1/recovery/drivers");
  return response.data;
}

export async function createHistoricalRoute(
  request: CreateHistoricalRouteRequest
):Promise<void>{
  await axiosClient.post<void>("/api/v1/recovery/routes", request);
}