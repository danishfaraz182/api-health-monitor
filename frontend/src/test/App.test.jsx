import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import LoginPage from '../pages/LoginPage';
import RegisterPage from '../pages/RegisterPage';
import DashboardPage from '../pages/DashboardPage';
import ProtectedRoute from '../routes/ProtectedRoute';
import * as AuthContextModule from '../context/AuthContext';
import * as apiModule from '../services/api';

describe('TrustFlow Pulse Frontend Suite', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('validates LoginPage fields and submits credentials to login()', async () => {
    const mockLogin = vi.fn().mockResolvedValue({ user: { id: 1, role: 'ADMIN' } });
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      login: mockLogin,
      isAuthenticated: false,
      isAdmin: false,
      loading: false,
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    );

    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(screen.getByText(/email address is required/i)).toBeInTheDocument();
    expect(screen.getByText(/password is required/i)).toBeInTheDocument();
    expect(mockLogin).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText(/email address/i), 'admin@trustflow.io');
    await user.type(screen.getByLabelText(/password/i), 'Admin@12345');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(mockLogin).toHaveBeenCalledWith('admin@trustflow.io', 'Admin@12345');
    });
  });

  it('validates RegisterPage password requirements and matching passwords', async () => {
    const mockRegister = vi.fn().mockResolvedValue({ message: 'Registration successful' });
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      register: mockRegister,
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <RegisterPage />
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/full name/i), 'Jane Doe');
    await user.type(screen.getByLabelText(/work email/i), 'jane@trustflow.io');
    await user.type(screen.getByLabelText(/^password$/i), 'weak');
    await user.type(screen.getByLabelText(/confirm password/i), 'different');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    expect(screen.getByText(/password does not meet all security requirements/i)).toBeInTheDocument();
    expect(screen.getByText(/passwords do not match/i)).toBeInTheDocument();
    expect(mockRegister).not.toHaveBeenCalled();

    await user.clear(screen.getByLabelText(/^password$/i));
    await user.clear(screen.getByLabelText(/confirm password/i));
    await user.type(screen.getByLabelText(/^password$/i), 'Strong@1234');
    await user.type(screen.getByLabelText(/confirm password/i), 'Strong@1234');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    await waitFor(() => {
      expect(mockRegister).toHaveBeenCalledWith('Jane Doe', 'jane@trustflow.io', 'Strong@1234');
    });
  });

  it('enforces ProtectedRoute for unauthenticated and non-admin users', () => {
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      isAuthenticated: false,
      isAdmin: false,
      loading: false,
    });

    const { unmount } = render(
      <MemoryRouter initialEntries={['/thresholds']}>
        <Routes>
          <Route path="/login" element={<div>Login Screen</div>} />
          <Route
            path="/thresholds"
            element={
              <ProtectedRoute requireAdmin>
                <div>Admin Thresholds</div>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    );
    expect(screen.getByText('Login Screen')).toBeInTheDocument();
    unmount();

    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      isAuthenticated: true,
      isAdmin: false,
      loading: false,
    });

    render(
      <MemoryRouter initialEntries={['/thresholds']}>
        <Routes>
          <Route path="/dashboard" element={<div>Dashboard Screen</div>} />
          <Route
            path="/thresholds"
            element={
              <ProtectedRoute requireAdmin>
                <div>Admin Thresholds</div>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    );
    expect(screen.getByText('Dashboard Screen')).toBeInTheDocument();
  });

  it('renders DashboardPage telemetry fetched from backend APIs', async () => {
    vi.spyOn(apiModule.dashboardApi, 'getOverview').mockResolvedValue({
      totalServices: 5,
      healthyServices: 3,
      warningServices: 1,
      criticalServices: 1,
      downServices: 0,
      openIncidents: 2,
      overallSystemHealth: 'CRITICAL',
      averageRiskScore: 34.5,
      lastUpdatedAt: '2026-12-12T10:00:00Z',
      latestMonitoringActivityAt: '2026-12-12T09:59:30Z',
      containsSimulatedData: true,
      metricsTrend: [
        {
          timestampLabel: '09:45',
          avgResponseTimeMs: 210,
          avgDbConnectionUsagePct: 55,
          avgFailureRatePct: 1.2,
          avgTimeoutRatePct: 0.8,
          sampleCount: 5,
        },
      ],
      riskDistribution: [
        { label: '0-29 (Healthy)', category: 'HEALTHY', count: 3 },
        { label: '90-100 (Critical)', category: 'CRITICAL', count: 1 },
      ],
    });
    vi.spyOn(apiModule.dashboardApi, 'getServices').mockResolvedValue([
      {
        id: 1,
        name: 'Payment Processing Service',
        environment: 'PRODUCTION',
        healthStatus: 'CRITICAL',
        latestResponseTimeMs: 890,
        currentRiskScore: 100,
      },
    ]);
    vi.spyOn(apiModule.dashboardApi, 'getRecentIncidents').mockResolvedValue([
      {
        id: 10,
        incidentCode: 'INC-20261212-AB12CD',
        serviceName: 'Payment Processing Service',
        severity: 'CRITICAL',
        status: 'OPEN',
        createdAt: '2026-12-12T09:58:00Z',
      },
    ]);

    render(
      <MemoryRouter>
        <DashboardPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('System Health Overview')).toBeInTheDocument();
      expect(screen.getByText('Includes Simulated Demo Metrics')).toBeInTheDocument();
      expect(screen.getByText('INC-20261212-AB12CD')).toBeInTheDocument();
      expect(screen.getAllByText('Payment Processing Service').length).toBeGreaterThan(0);
    });
  });
});
