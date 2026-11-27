import { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Spin } from 'antd';
import { authApi } from './api/authApi';
import { useAuthStore } from './store/authStore';
import { AppShell } from './layouts/AppShell';
import { PermissionGuard } from './components/PermissionGuard';
import { LoginPage } from './pages/auth/LoginPage';
import { DashboardPage } from './pages/dashboard/DashboardPage';
import { UsersPage } from './pages/admin/UsersPage';
import { AuditLogsPage } from './pages/admin/AuditLogsPage';
import { PatientsPage } from './pages/patients/PatientsPage';
import { AppointmentsPage } from './pages/appointments/AppointmentsPage';
import { ClinicalPage } from './pages/clinical/ClinicalPage';
import { PharmacyPage } from './pages/pharmacy/PharmacyPage';
import { LabPage } from './pages/lab/LabPage';
import { BillingPage } from './pages/billing/BillingPage';
import { PortalPage } from './pages/portal/PortalPage';

let initialRefreshPromise: ReturnType<typeof authApi.refresh> | null = null;

export function App() {
  const isHydrated = useAuthStore((s) => s.isHydrated);
  const setSession = useAuthStore((s) => s.setSession);
  const markHydrated = useAuthStore((s) => s.markHydrated);

  useEffect(() => {
    if (!initialRefreshPromise) {
      initialRefreshPromise = authApi.refresh().finally(() => {
        initialRefreshPromise = null;
      });
    }
    initialRefreshPromise
      .then((res) => {
        if (res.accessToken && res.user) {
          setSession(res.accessToken, res.user);
        } else {
          markHydrated();
        }
      })
      .catch(() => {
        markHydrated();
      });
  }, [setSession, markHydrated]);

  if (!isHydrated) {
    return (
      <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
        <Spin size="large" />
      </div>
    );
  }

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/portal" element={<PortalPage />} />
        <Route
          path="/"
          element={
            <PermissionGuard>
              <AppShell />
            </PermissionGuard>
          }
        >
          <Route index element={<DashboardPage />} />
          <Route
            path="patients"
            element={
              <PermissionGuard permission="PATIENT_READ">
                <PatientsPage />
              </PermissionGuard>
            }
          />
          <Route
            path="appointments"
            element={
              <PermissionGuard permission="APPT_READ">
                <AppointmentsPage />
              </PermissionGuard>
            }
          />
          <Route
            path="clinical"
            element={
              <PermissionGuard permission="EMR_READ">
                <ClinicalPage />
              </PermissionGuard>
            }
          />
          <Route
            path="pharmacy"
            element={
              <PermissionGuard permission="PHARM_READ">
                <PharmacyPage />
              </PermissionGuard>
            }
          />
          <Route
            path="lab"
            element={
              <PermissionGuard permission="LAB_READ">
                <LabPage />
              </PermissionGuard>
            }
          />
          <Route
            path="billing"
            element={
              <PermissionGuard permission="BILLING_READ">
                <BillingPage />
              </PermissionGuard>
            }
          />
          <Route
            path="admin/users"
            element={
              <PermissionGuard permission="USER_READ">
                <UsersPage />
              </PermissionGuard>
            }
          />
          <Route
            path="admin/audit-logs"
            element={
              <PermissionGuard permission="AUDIT_READ">
                <AuditLogsPage />
              </PermissionGuard>
            }
          />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
