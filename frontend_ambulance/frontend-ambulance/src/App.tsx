import "./App.css";
import { Navigate, Route, Routes } from "react-router-dom";
import { LoginPage } from "./pages/LoginPage";
import { DashboardPage } from "./pages/DashboardPage";
import { TransportOrderCrewPreviewPage } from "./pages/TransportOrderCrewPreviewPage";
import { MainLayout } from "./layouts/MainLayout";
import { MyRoutesPage } from "./pages/MyRoutesPage";
import { CreateTransportOrderPage } from "./pages/CreateTransportOrderPage";
import { MyTransportOrdersPage } from "./pages/MyTransportOrdersPage";
import { TransportOrderDetailsPage } from "./pages/TransportOrderDetailsPage";
import { CreateShiftPage } from "./pages/CreateShiftPage";
import { RefuelingsPage } from "./pages/RefuelingsPage";
import { ManagerCreateTransportOrderPage } from "./pages/ManagerCreateTransportOrderPage";
import { ProtectedRoute } from "./routes/ProtectedRoute";
import { UnauthorizedPage } from "./pages/UnauthorizedPage";
import { ManagerDashboardPage } from "./pages/ManagerDashboardPage";
import { ManagerEditTransportOrderPage } from "./pages/ManagerEditTransportOrderPage";
import { ManagerUsersPage } from "./pages/ManagerUsersPage";
import { ManagerAmbulancesPage } from "./pages/ManagerAmbulancesPage"
import { ChangeTemporaryPasswordPage } from "./pages/ChangeTemporaryPasswordPage";
import { ChangePasswordPage } from "./pages/ChangePasswordPage";
import { ManagerReportsPage } from "./pages/ManagerReportsPage";
import { ManagerDailyReportPage } from "./pages/ManagerDailyReportPage";
import { ReportsLayout } from "./layouts/ReportsLayout";
import { ManagerDriverReportPage } from "./pages/ManagerDriverReportPage";
import { RecoveryRoutePage } from "./pages/RecoveryRoutePage";
import { RecoveryRoutesPage } from "./pages/RecoveryRoutesPage";
import { RecoveryLayout } from "./layouts/RecoveryLayout";
import { HistoricalRoutesPage } from "./pages/HistoricalRoutesPage";


function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/change-temporary-password" element={<ChangeTemporaryPasswordPage />} />
      <Route path="/unauthorized" element={<UnauthorizedPage />} />

      <Route
        element={
          <ProtectedRoute allowedRoles={["ADMIN", "MANAGER", "DRIVER", "SANITARY"]} />
        }
      >
        <Route element={<MainLayout />}>
          <Route
            path="/transport-orders/:orderId/details"
            element={<TransportOrderDetailsPage />}
          />
          <Route path="/change-password" element={<ChangePasswordPage />} />

          <Route path="/recovery/routes" element={<RecoveryLayout />}>
            <Route index element={<RecoveryRoutesPage />} />

            <Route element={<ProtectedRoute allowedRoles={["ADMIN", "MANAGER"]} />}>
              <Route path="history" element={<HistoricalRoutesPage />} />
            </Route>

            <Route path=":routeId" element={<RecoveryRoutePage />} />
          </Route>
        </Route>
      </Route>

      <Route path="/recovery/routes" element={<RecoveryLayout />}>
        <Route index element={<RecoveryRoutesPage />} />

        <Route element={<ProtectedRoute allowedRoles={["ADMIN", "MANAGER"]} />}>
          <Route path="history" element={<HistoricalRoutesPage />} />
        </Route>

        <Route path=":routeId" element={<RecoveryRoutePage />} />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={["DRIVER", "SANITARY"]} />}>
        <Route element={<MainLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/shifts/create" element={<CreateShiftPage />} />
          <Route path="/transport-orders/create" element={<CreateTransportOrderPage />} />
          <Route path="/transport-orders/me" element={<MyTransportOrdersPage />} />
          <Route
            path="/transport-orders/:orderId/preview"
            element={<TransportOrderCrewPreviewPage />}
          />
          <Route path="/routes/me" element={<MyRoutesPage />} />
          <Route path="/refuelings" element={<RefuelingsPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={["MANAGER", "ADMIN"]} />}>
        <Route element={<MainLayout />}>
          <Route path="/manager/dashboard" element={<ManagerDashboardPage />} />
          <Route
            path="/manager/transport-orders/create"
            element={<ManagerCreateTransportOrderPage />}
          />
          <Route path="/manager/transport-orders/:orderId/edit" element={<ManagerEditTransportOrderPage />} />

          <Route path="/manager/users" element={<ManagerUsersPage />} />
          <Route path="/manager/ambulances" element={<ManagerAmbulancesPage />} />

          <Route path="/manager/reports" element={<ReportsLayout />}>
            <Route index element={<ManagerReportsPage />} />
            <Route path="daily" element={<ManagerDailyReportPage />} />
            <Route path="drivers" element={<ManagerDriverReportPage />} />
          </Route>



        </Route>
      </Route>

      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}

export default App;