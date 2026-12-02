import { NavLink, Outlet } from "react-router-dom";
import { getCurrentUserRole } from "../utils/auth";
import "../components/navigation/ReportTabs.css";
import "./ReportsLayout.css";

export function RecoveryLayout() {
  const role = getCurrentUserRole();
  const canAddHistoricalRoutes = role === "ADMIN" || role === "MANAGER";

  return (
    <div className="reports-layout">
      <div className="reports-layout__navigation">
        <nav className="report-tabs" aria-label="Wznawianie pracy po awarii">
          <NavLink to="/recovery/routes" end>
            Przywracanie pracy po awarii
          </NavLink>

          {canAddHistoricalRoutes && (
            <NavLink to="/recovery/routes/history">
              Uzupełnianie historycznych wyjazdów
            </NavLink>
          )}
        </nav>
      </div>

      <Outlet />
    </div>
  );
}